package com.github.xpenatan.gdx.teavm.backends.shared.config.plugin.compat;

import org.teavm.model.ClassHolder;
import org.teavm.model.ClassHolderTransformer;
import org.teavm.model.ClassHolderTransformerContext;
import org.teavm.model.MethodDescriptor;
import org.teavm.model.MethodReference;
import org.teavm.model.instructions.BinaryInstruction;
import org.teavm.model.instructions.BinaryOperation;
import org.teavm.model.instructions.BranchingCondition;
import org.teavm.model.instructions.BranchingInstruction;
import org.teavm.model.instructions.GetFieldInstruction;
import org.teavm.model.instructions.IntegerConstantInstruction;
import org.teavm.model.instructions.InvocationType;
import org.teavm.model.instructions.InvokeInstruction;
import org.teavm.runtime.GC;
import org.teavm.runtime.RuntimeObject;

/** Use the collector's generational liveness test when rebuilding its list of direct NIO buffers. */
final class DirectBufferLiveness implements ClassHolderTransformer {
    private static final MethodDescriptor PROCESS_BUFFERS = new MethodDescriptor("processDirectBuffers", void.class);
    private static final MethodReference IS_MARKED = new MethodReference(GC.class, "isMarked", RuntimeObject.class, boolean.class);

    @Override
    public void transformClass(ClassHolder cls, ClassHolderTransformerContext context) {
        if (!cls.getName().equals(GC.class.getName()) || cls.getMethod(IS_MARKED.getDescriptor()) == null) return;
        var method = cls.getMethod(PROCESS_BUFFERS);
        if (method == null || method.getProgram() == null) return;

        for (var block : method.getProgram().getBasicBlocks()) {
            for (var instruction : block) {
                if (instruction instanceof BranchingInstruction branch) useCollectorLiveness(branch);
            }
        }
    }

    private static void useCollectorLiveness(BranchingInstruction branch) {
        // Match the zero test on (buffer.classReference & GC_MARKED).
        if (branch.getCondition() != BranchingCondition.EQUAL && branch.getCondition() != BranchingCondition.NOT_EQUAL) return;
        if (!(branch.getPrevious() instanceof BinaryInstruction bits)
                || bits.getOperation() != BinaryOperation.AND || bits.getReceiver() != branch.getOperand()) return;
        if (!(bits.getPrevious() instanceof IntegerConstantInstruction mask)
                || mask.getConstant() != RuntimeObject.GC_MARKED || mask.getReceiver() != bits.getSecondOperand()) return;
        if (!(mask.getPrevious() instanceof GetFieldInstruction header)
                || !header.getField().getFieldName().equals("classReference") || header.getReceiver() != bits.getFirstOperand()) return;

        // Old buffers can be live without a mark bit during a young-generation collection.
        // Unlinking them leaves stale nextRef pointers for the next compaction.
        var live = new InvokeInstruction();
        live.setType(InvocationType.SPECIAL);
        live.setMethod(IS_MARKED);
        live.setArguments(header.getInstance());
        live.setReceiver(bits.getReceiver());
        live.setLocation(bits.getLocation());
        bits.replace(live);
    }
}
