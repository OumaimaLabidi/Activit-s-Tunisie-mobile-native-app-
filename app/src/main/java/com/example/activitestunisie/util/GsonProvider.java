package com.example.activitestunisie.util;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;
import java.io.IOException;

public class GsonProvider {
    private static Gson instance;

    public static synchronized Gson getGson() {
        if (instance == null) {
            TypeAdapter<Boolean> booleanTypeAdapter = new TypeAdapter<Boolean>() {
                @Override
                public void write(JsonWriter out, Boolean value) throws IOException {
                    if (value == null) {
                        out.nullValue();
                    } else {
                        out.value(value);
                    }
                }

                @Override
                public Boolean read(JsonReader in) throws IOException {
                    JsonToken peek = in.peek();
                    if (peek == JsonToken.NULL) {
                        in.nextNull();
                        return false;
                    }
                    if (peek == JsonToken.BOOLEAN) {
                        return in.nextBoolean();
                    }
                    if (peek == JsonToken.NUMBER) {
                        return in.nextInt() != 0;
                    }
                    if (peek == JsonToken.STRING) {
                        String str = in.nextString().trim();
                        return "1".equalsIgnoreCase(str) || "true".equalsIgnoreCase(str);
                    }
                    in.skipValue();
                    return false;
                }
            };

            instance = new GsonBuilder()
                    .registerTypeAdapter(Boolean.class, booleanTypeAdapter)
                    .registerTypeAdapter(boolean.class, booleanTypeAdapter)
                    .setLenient()
                    .create();
        }
        return instance;
    }
}
