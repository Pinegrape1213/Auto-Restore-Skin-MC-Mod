package net.pinegrape1213.ars.client.storage.file;

import net.pinegrape1213.ars.client.storage.entry.WorldStorageEntry;

import java.util.ArrayList;
import java.util.List;

public class WorldStorageFile {
    public int version = 1; public long revision = 0; public List<WorldStorageEntry> skins = new ArrayList<>();
}
