package net.pinegrape1213.ars.client.storage;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;
import java.util.Base64;

public final class ByteArrayTypeAdapter extends TypeAdapter<byte[]> {
    @Override public void write(JsonWriter out, byte[] value) throws IOException {
        if (value == null || value.length == 0) {out.nullValue(); return;}
        out.value(Base64.getEncoder().encodeToString(value));}

    @Override public byte[] read(JsonReader in) throws IOException {
        if (in.peek() == JsonToken.NULL) {in.nextNull(); return new byte[0];}
        String text = in.nextString(); if (text == null || text.isBlank()) return new byte[0];
        try {return Base64.getDecoder().decode(text);} catch (IllegalArgumentException e) {return new byte[0];}
    }
}