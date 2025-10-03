package com.logwars.engine.index;

import com.logwars.engine.dict.StringDictionary;

import java.io.IOException;
import java.nio.file.Path;

public class IndexContext {
    private final IndexDirectory directory;
    private final StringDictionary userDictionary;
    private final StringDictionary actionDictionary;

    public IndexContext(Path path) throws IOException {
        this.directory = new IndexDirectory(path);
        Path dictDir = path.resolve("dict");
        this.userDictionary = StringDictionary.load(dictDir, "users");
        this.actionDictionary = StringDictionary.load(dictDir, "actions");
    }

    public IndexDirectory getDirectory() {
        return directory;
    }

    public StringDictionary getUserDictionary() {
        return userDictionary;
    }

    public StringDictionary getActionDictionary() {
        return actionDictionary;
    }
}
