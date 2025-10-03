package com.logwars.engine.dict;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StringDictionaryTest {

    @Test
    void saveAndLoadRoundTrip() throws Exception {
        StringDictionary dict = new StringDictionary();
        dict.getOrAdd("alpha");
        dict.getOrAdd("beta");
        dict.getOrAdd("gamma");
        Path dir = Files.createTempDirectory("dict-test");
        dict.save(dir, "users");
        StringDictionary loaded = StringDictionary.load(dir, "users");
        assertEquals(dict.size(), loaded.size());
        assertEquals("alpha", loaded.getByCode(0));
        assertEquals(1, loaded.getCode("beta"));
    }
}
