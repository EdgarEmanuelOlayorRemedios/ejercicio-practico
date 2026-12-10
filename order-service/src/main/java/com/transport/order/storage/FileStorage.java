package com.transport.order.storage;

import java.io.InputStream;

public interface FileStorage {

    void store(InputStream content, String storageKey);

    void delete(String storageKey);
}
