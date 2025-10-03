package com.logwars.engine.alg;

import com.logwars.engine.build.CsvIndexer;
import com.logwars.engine.index.IndexContext;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class QueryEngineIntegrationTest {

    @Test
    void buildAndQueryExample() throws Exception {
        Path tempDir = Files.createTempDirectory("index");
        Path data = Path.of("..", "data", "example.csv").toAbsolutePath().normalize();
        CsvIndexer indexer = new CsvIndexer(data, tempDir, 4, 12);
        indexer.build();
        IndexContext context = new IndexContext(tempDir);
        QueryEngine engine = new QueryEngine(context);
        long distinct = engine.countDistinctUsers(1759415395000L, 1759418010311L);
        assertEquals(6, distinct);
        String topK = engine.topKActions(1759415395000L, 1759418010311L, 2);
        assertEquals("[{\"actionId\":\"88a4a464-8a88-c3bb-29ec-354d63af0e7e\",\"count\":3},{\"actionId\":\"53ab446a-cb09-74e9-4597-48c615482e28\",\"count\":2}]", topK);
        long count = engine.countUserAction("kuyxmftc.ejems@eaovyd.example", "88a4a464-8a88-c3bb-29ec-354d63af0e7e", 1759415395000L, 1759418010311L);
        assertEquals(2, count);
    }
}
