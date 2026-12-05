package com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.compat;

import static com.google.common.truth.Truth.assertThat;

import org.junit.Test;
import org.teavm.model.MethodReference;
import org.teavm.model.Program;
import org.teavm.model.ValueType;
import org.teavm.model.instructions.ArrayElementType;
import org.teavm.model.instructions.CastInstruction;
import org.teavm.model.instructions.ExitInstruction;
import org.teavm.model.instructions.GetElementInstruction;
import org.teavm.model.instructions.InvocationType;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.model.util.DefaultVariableCategoryProvider;
import org.teavm.model.util.RegisterAllocator;
import org.teavm.model.util.TypeInferer;
import org.teavm.model.util.VariableType;
import org.teavm.runtime.Fiber;

public class TeaVMCArrayRestoreTargetTest {
    @Test
    public void restoredIntArrayLoadKeepsItsTypeAfterRegisterAllocation() {
        assertThat(inferredElementType(ValueType.arrayOf(ValueType.INTEGER), ArrayElementType.INT))
                .isEqualTo(VariableType.INT);
    }

    @Test
    public void restoredNestedArrayKeepsItsPrimitiveElementType() {
        assertThat(inferredElementType(ValueType.arrayOf(ValueType.arrayOf(ValueType.INTEGER)),
                ArrayElementType.OBJECT, ArrayElementType.INT)).isEqualTo(VariableType.INT);
    }

    private static VariableType inferredElementType(ValueType arrayType, ArrayElementType... reads) {
        var method = new MethodReference("test.NativeResume", "read",
                ValueType.object(Fiber.class.getName()), ValueType.INTEGER, ValueType.INTEGER);
        var program = new Program();
        program.createVariable(); // 'this'
        var fiber = program.createVariable();
        var index = program.createVariable();
        var block = program.createBasicBlock();

        var pop = new InvokeInstruction();
        pop.setType(InvocationType.SPECIAL);
        pop.setMethod(new MethodReference(Fiber.class, "popObject", Object.class));
        pop.setInstance(fiber);
        pop.setReceiver(program.createVariable());
        block.add(pop);

        var array = new CastInstruction();
        array.setWeak(true);
        array.setTargetType(arrayType);
        array.setValue(pop.getReceiver());
        array.setReceiver(program.createVariable());
        block.add(array);

        var value = array.getReceiver();
        for(var read : reads) {
            var load = new GetElementInstruction(read);
            load.setArray(value);
            load.setIndex(index);
            value = program.createVariable();
            load.setReceiver(value);
            block.add(load);
        }

        var exit = new ExitInstruction();
        exit.setValueToReturn(value);
        block.add(exit);

        TeaVMCArrayRestoreTarget.preserveArrayTypes(program);
        new RegisterAllocator(new DefaultVariableCategoryProvider()).allocateRegisters(method, program, true);
        var types = new TypeInferer();
        types.inferTypes(program, method);
        return types.typeOf(exit.getValueToReturn().getIndex());
    }
}
