/*******************************************************************************
 * Copyright 2011 See AUTHORS file.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 ******************************************************************************/
package emulate.com.badlogic.gdx.utils;

import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import com.github.xpenatan.gdx.teavm.backends.web.gen.Emulate;
import java.util.Arrays;

// TODO: Remove once TeaVM Wasm GC correctly compiles the Ragel loop in libGDX's JsonReader.parse.
@Emulate(value = JsonReader.class, updateCode = true)
public class JsonReaderEmu extends JsonReader {
    // References to fields on the original JsonReader. Its initializer owns the Ragel tables.
    private static short[] _json_key_offsets, _json_index_offsets;
    private static char[] _json_trans_keys;
    private static byte[] _json_single_lengths, _json_range_lengths, _json_indicies;
    private static byte[] _json_trans_targs, _json_trans_actions, _json_eof_actions, _json_actions;
    private static int json_start, json_en_array, json_en_object, json_error;
    private Array<JsonValue> elements;
    private JsonValue current, root;
    private boolean stop;

    @Override
    @Emulate
    public JsonValue parse(char[] data, int offset, int length) {
        // libGDX uses length as the exclusive end index, including for nonzero offsets.
        int p = offset, state = json_start;
        int[] stack = new int[4];
        int depth = 0, tokenStart = 0;
        String name = null;
        boolean readingName = false, unquoted = false;
        RuntimeException failure = null;
        stop = false;
        try {
            while(!stop && state != json_error) {
                boolean atEnd = p == length;
                int actions;
                if(atEnd) {
                    actions = _json_eof_actions[state];
                }
                else {
                    int transition = findTransition(state, data[p]);
                    state = _json_trans_targs[transition];
                    actions = _json_trans_actions[transition];
                }
                int count = _json_actions[actions++];
                for(int i = 0; i < count && !stop; i++) {
                    int action = _json_actions[actions++];
                    switch(action) {
                        case 0: // The next token is a field name.
                            readingName = true;
                            break;
                        case 1: // Finish a name or scalar.
                            String token = new String(data, tokenStart, p - tokenStart);
                            if(token.indexOf('\\') >= 0) token = unescape(token);
                            if(readingName) {
                                name = token;
                                readingName = false;
                            }
                            else {
                                emitValue(name, token, unquoted, data, tokenStart, p);
                                name = null;
                            }
                            unquoted = false;
                            break;
                        case 2: // Enter an object.
                        case 4: // Enter an array.
                            boolean object = action == 2;
                            if(object) startObject(name);
                            else startArray(name);
                            name = null;
                            if(depth == stack.length) stack = Arrays.copyOf(stack, depth * 2);
                            stack[depth++] = state;
                            state = object ? json_en_object : json_en_array;
                            break;
                        case 3: // Leave an object.
                        case 5: // Leave an array.
                            pop();
                            if(!stop) state = stack[--depth];
                            break;
                        case 6: // Skip a line or block comment.
                            if(data[p++] == '/') {
                                while(p < length && data[p] != '\n') p++;
                                p--;
                            }
                            else {
                                while(p + 1 < length && (data[p] != '*' || data[p + 1] != '/')) p++;
                                if(p + 1 >= length) {
                                    p = length;
                                    throw new ArrayIndexOutOfBoundsException(p);
                                }
                                p++;
                            }
                            break;
                        case 7: // The delimiter is processed by the next transition.
                            unquoted = true;
                            tokenStart = p;
                            while(p < length && !endsUnquoted(data, p, length, readingName)) p++;
                            do {
                                p--;
                                if(p < 0) throw new ArrayIndexOutOfBoundsException(p);
                            } while(Character.isSpace(data[p]));
                            break;
                        case 8:
                            tokenStart = ++p;
                            if(p == length) throw new ArrayIndexOutOfBoundsException(p);
                            while(p < length && data[p] != '"') {
                                if(data[p++] == '\\') {
                                    if(p == length) throw new ArrayIndexOutOfBoundsException(p);
                                    p++;
                                }
                            }
                            p--;
                            break;
                    }
                }
                if(atEnd || stop || state == json_error) break;
                p++;
            }
        }
        catch(RuntimeException ex) {
            failure = ex;
        }

        JsonValue result = root;
        root = null;
        current = null;
        if(!stop) {
            if(p < length) {
                if(p < 0) throw new StringIndexOutOfBoundsException(p);
                int line = 1;
                for(int i = 0; i < p; i++) {
                    if(data[i] == '\n') line++;
                }
                int start = Math.max(0, p - 32);
                String message = new StringBuilder("Error parsing JSON on line ").append(line).append(" near: ")
                    .append(data, start, p - start).append("*ERROR*").append(data, p, Math.min(64, length - p)).toString();
                throw new SerializationException(message, failure);
            }
            if(elements.size != 0) {
                JsonValue element = elements.peek();
                elements.clear();
                throw new SerializationException(element != null && element.isObject()
                    ? "Error parsing JSON, unmatched brace." : "Error parsing JSON, unmatched bracket.");
            }
            if(failure != null) throw new SerializationException("Error parsing JSON: ".concat(new String(data)), failure);
        }
        return result;
    }

    @Emulate
    private static int findTransition(int state, char ch) {
        int key = _json_key_offsets[state], index = _json_index_offsets[state];
        int singles = _json_single_lengths[state];
        int match = Arrays.binarySearch(_json_trans_keys, key, key + singles, ch);
        if(match >= 0) return _json_indicies[index + match - key];
        key += singles;
        index += singles;
        int ranges = _json_range_lengths[state];
        for(int i = 0; i < ranges; i++, key += 2) {
            if(ch >= _json_trans_keys[key] && ch <= _json_trans_keys[key + 1]) return _json_indicies[index + i];
        }
        return _json_indicies[index + ranges];
    }

    @Emulate
    private static boolean endsUnquoted(char[] data, int p, int end, boolean readingName) {
        char ch = data[p];
        if(ch == '\r' || ch == '\n') return true;
        if(ch == '/' && p + 1 < end && (data[p + 1] == '/' || data[p + 1] == '*')) return true;
        return readingName ? ch == ':' : ch == '}' || ch == ']' || ch == ',';
    }

    @Emulate
    private void emitValue(String name, String token, boolean unquoted, char[] data, int start, int end) {
        if(unquoted) {
            if("true".equals(token) || "false".equals(token)) {
                bool(name, "true".equals(token));
                return;
            }
            if("null".equals(token)) {
                string(name, null);
                return;
            }
            boolean decimal = false, numeric = true;
            for(int i = start; i < end; i++) {
                char ch = data[i];
                if(ch == '.' || ch == 'e' || ch == 'E') decimal = true;
                else if(ch != '+' && ch != '-' && (ch < '0' || ch > '9')) {
                    numeric = false;
                    break;
                }
            }
            if(numeric) {
                try {
                    if(decimal) number(name, Double.parseDouble(token), token);
                    else number(name, Long.parseLong(token), token);
                    return;
                }
                catch(NumberFormatException ignored) {
                    // libGDX treats invalid numbers and out-of-range integers as strings.
                }
            }
        }
        string(name, token);
    }
}
