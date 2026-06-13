package com.example.indexer;

/**
 * Lookup interface backed by the content index.
 * Synchronous call — the caller receives the resolved entry
 * for the given key once the index has served it.
 */
interface IIndexerService {
    String resolveEntry(String key);
}
