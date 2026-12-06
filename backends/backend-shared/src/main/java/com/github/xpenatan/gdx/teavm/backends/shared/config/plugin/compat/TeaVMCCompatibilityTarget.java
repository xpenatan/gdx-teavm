package com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.compat;

import com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.DelegatingTeaVMTarget;
import com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.TeaVMTargetInstaller;
import org.teavm.model.MethodReader;
import org.teavm.model.MethodReference;
import org.teavm.model.Program;
import org.teavm.model.ValueType;
import org.teavm.model.instructions.ArrayElementType;
import org.teavm.model.instructions.CastInstruction;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.model.instructions.UnwrapArrayInstruction;
import org.teavm.runtime.Fiber;
import org.teavm.vm.TeaVMTarget;
import org.teavm.vm.spi.TeaVMHost;

/** Preserves array element types when a TeaVM C fiber resumes. */
public final class TeaVMCCompatibilityTarget extends DelegatingTeaVMTarget {
    private static final MethodReference POP_OBJECT = new MethodReference(Fiber.class, "popObject", Object.class);

    public TeaVMCCompatibilityTarget(TeaVMTarget delegate) {
        super(delegate);
    }

    public static void install(TeaVMHost host) {
        host.add(new DirectBufferLiveness());
        TeaVMTargetInstaller.install(host, TeaVMCCompatibilityTarget.class, TeaVMCCompatibilityTarget::new);
    }

    @Override
    public void afterOptimizations(Program program, MethodReader method) {
        super.afterOptimizations(program, method);
        preserveRestoredArrayTypes(program);
    }

    static void preserveRestoredArrayTypes(Program program) {
        for(var block : program.getBasicBlocks()) {
            for(var instruction : block) {
                if(instruction instanceof CastInstruction cast && cast.isWeak()
                        && cast.getTargetType() instanceof ValueType.Array array
                        && cast.getPrevious() instanceof InvokeInstruction pop
                        && POP_OBJECT.equals(pop.getMethod()) && pop.getReceiver() == cast.getValue()) {
                    unwrapRestoredArray(program, cast, array);
                }
            }
        }
    }

    private static void unwrapRestoredArray(Program program, CastInstruction cast, ValueType.Array array) {
        if(cast.getNext() instanceof UnwrapArrayInstruction unwrap && unwrap.getArray() == cast.getReceiver()) {
            return;
        }
        // The unwrap emits the same pointer in C and carries the element type through register allocation.
        var restored = program.createVariable();
        var data = new UnwrapArrayInstruction(elementType(array.getItemType()));
        data.setArray(restored);
        data.setReceiver(cast.getReceiver());
        data.setLocation(cast.getLocation());
        cast.setReceiver(restored);
        cast.insertNext(data);
    }

    private static ArrayElementType elementType(ValueType type) {
        if(!(type instanceof ValueType.Primitive primitive)) return ArrayElementType.OBJECT;
        return switch(primitive.getKind()) {
            case BOOLEAN, BYTE -> ArrayElementType.BYTE;
            case CHARACTER -> ArrayElementType.CHAR;
            case SHORT -> ArrayElementType.SHORT;
            case INTEGER -> ArrayElementType.INT;
            case LONG -> ArrayElementType.LONG;
            case FLOAT -> ArrayElementType.FLOAT;
            case DOUBLE -> ArrayElementType.DOUBLE;
        };
    }
}
