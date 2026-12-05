package com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.compat;

import com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.DelegatingTeaVMTarget;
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

/** Preserves primitive element types when TeaVM 0.17.1 restores an array from a suspended C fiber. */
final class TeaVMCArrayRestoreTarget extends DelegatingTeaVMTarget {
    private static final MethodReference POP_OBJECT = new MethodReference(Fiber.class, "popObject", Object.class);

    TeaVMCArrayRestoreTarget(TeaVMTarget delegate) {
        super(delegate);
    }

    @Override
    public void afterOptimizations(Program program, MethodReader method) {
        super.afterOptimizations(program, method);
        preserveArrayTypes(program);
    }

    static void preserveArrayTypes(Program program) {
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
        // Once register allocation removes the last copy of an array, TeaVM 0.17.1 can lose
        // its element type. An explicit unwrap preserves the type and emits the same C pointer.
        var data = new UnwrapArrayInstruction(elementType(array.getItemType()));
        data.setReceiver(cast.getReceiver());
        cast.setReceiver(program.createVariable());
        data.setArray(cast.getReceiver());
        data.setLocation(cast.getLocation());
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
