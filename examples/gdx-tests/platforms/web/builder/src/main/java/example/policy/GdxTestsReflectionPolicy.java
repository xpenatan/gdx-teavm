package example.policy;

import com.github.xpenatan.gdx.teavm.backends.shared.config.reflection.GdxReflectionHelper;
import org.teavm.extension.Autoregistered;
import org.teavm.extension.spi.reflection.SimpleReflectionPolicy;

@Autoregistered
public class GdxTestsReflectionPolicy extends SimpleReflectionPolicy {
    @Override
    protected void setup() {
        GdxReflectionHelper.applyDefaults(this::selectClasses);
        selectClass("com.badlogic.gdx.math.Interpolation").reflectableFields(field -> true);
        selectClasses(type -> type.name().startsWith("com.badlogic.gdx.tests.JsonTest$"))
                .foundByName().reflectableFields(field -> true)
                .reflectableMethods(method -> method.isConstructor() && withParameterCount(0).test(method));
        // CollectionsTest constructs, copies and exercises each collection through ClassReflection.
        for(String name : new String[] {"ObjectMap", "OrderedMap", "IdentityMap", "ArrayMap", "ObjectFloatMap",
                "ObjectIntMap", "IntFloatMap", "IntIntMap", "IntMap", "LongMap", "Array", "BooleanArray", "ByteArray",
                "CharArray", "FloatArray", "IntArray", "LongArray", "ShortArray", "SnapshotArray", "ObjectSet",
                "OrderedSet", "IdentitySet", "IntSet", "LongSet"}) {
            selectClass("com.badlogic.gdx.utils." + name)
                    .reflectableFields(field -> field.name().equals("ordered"))
                    .reflectableMethods(method -> method.isConstructor() || method.name().equals("put")
                            || method.name().equals("add") || method.name().equals("clear"));
        }
    }
}
