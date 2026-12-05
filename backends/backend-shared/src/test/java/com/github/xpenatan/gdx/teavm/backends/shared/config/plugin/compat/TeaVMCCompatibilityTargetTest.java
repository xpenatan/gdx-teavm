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

public class TeaVMCCompatibilityTargetTest {
    private static final MethodReference READ = new MethodReference("test.NativeResume", "read",
            ValueType.object(Fiber.class.getName()), ValueType.INTEGER, ValueType.INTEGER);

    @Test
    public void restoredIntArrayReturnsAnIntAfterRegisterAllocation() {
        var program = arrayRead(ValueType.arrayOf(ValueType.INTEGER), ArrayElementType.INT);
        assertThat(inferredReturnType(program)).isEqualTo(VariableType.INT);
    }

    @Test
    public void restoredNestedArrayReturnsAnIntAfterRegisterAllocation() {
        var program = arrayRead(ValueType.arrayOf(ValueType.arrayOf(ValueType.INTEGER)),
                ArrayElementType.OBJECT, ArrayElementType.INT);
        assertThat(inferredReturnType(program)).isEqualTo(VariableType.INT);
    }

    @Test
    public void anAlreadyUnwrappedRestoreKeepsItsExistingInstructions() {
        var program = arrayRead(ValueType.arrayOf(ValueType.INTEGER), ArrayElementType.INT);
        int originalVariables = program.variableCount();
        TeaVMCCompatibilityTarget.preserveRestoredArrayTypes(program);
        TeaVMCCompatibilityTarget.preserveRestoredArrayTypes(program);
        assertThat(program.variableCount()).isEqualTo(originalVariables + 1);
    }

    private static VariableType inferredReturnType(Program program) {
        TeaVMCCompatibilityTarget.preserveRestoredArrayTypes(program);
        new RegisterAllocator(new DefaultVariableCategoryProvider()).allocateRegisters(READ, program, true);
        var types = new TypeInferer();
        types.inferTypes(program, READ);
        var exit = (ExitInstruction)program.basicBlockAt(0).getLastInstruction();
        return types.typeOf(exit.getValueToReturn().getIndex());
    }

    private static Program arrayRead(ValueType arrayType, ArrayElementType... reads) {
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
        return program;
    }
}
