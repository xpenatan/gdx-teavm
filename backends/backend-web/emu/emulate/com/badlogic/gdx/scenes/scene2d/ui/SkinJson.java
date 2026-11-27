package emulate.com.badlogic.gdx.scenes.scene2d.ui;

import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.utils.GdxRuntimeException;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.github.xpenatan.gdx.teavm.backends.web.gen.Emulate;

// TODO: Remove once TeaVM Wasm GC correctly compiles the try/catch loop in Skin$1.readFields.
@Emulate(valueStr = "com.badlogic.gdx.scenes.scene2d.ui.Skin$1", updateCode = true)
public class SkinJson extends Json {
    // Skin$1 already holds its enclosing Skin in this field.
    private Skin this$0;

    @Override
    @Emulate
    public void readFields(Object object, JsonValue jsonMap) {
        if(jsonMap.has("parent")) {
            String parentName = readValue("parent", String.class, jsonMap);
            Class<?> parentType = object.getClass();
            while(!tryCopyParent(parentName, parentType, object)) {
                parentType = parentType.getSuperclass();
                if(parentType == Object.class) {
                    String message = "Unable to find parent resource with name: ".concat(String.valueOf(parentName));
                    SerializationException error = new SerializationException(message);
                    error.addTrace(jsonMap.child.trace());
                    throw error;
                }
            }
        }
        super.readFields(object, jsonMap);
    }

    @Emulate
    private boolean tryCopyParent(String parentName, Class<?> parentType, Object object) {
        try {
            copyFields(this$0.get(parentName, parentType), object);
            return true;
        }
        catch(GdxRuntimeException missingParent) {
            return false;
        }
    }
}
