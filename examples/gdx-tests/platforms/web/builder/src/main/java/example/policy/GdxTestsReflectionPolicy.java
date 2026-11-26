package example.policy;

import com.github.xpenatan.gdx.teavm.backends.shared.config.reflection.GdxReflectionHelper;
import org.teavm.extension.spi.reflection.SimpleReflectionPolicy;

public class GdxTestsReflectionPolicy extends SimpleReflectionPolicy {
    @Override
    protected void setup() {
        GdxReflectionHelper.applyDefaults(this::selectClasses);
    }
}
