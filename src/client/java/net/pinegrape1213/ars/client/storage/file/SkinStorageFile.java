package net.pinegrape1213.ars.client.storage.file;

import net.pinegrape1213.ars.client.storage.entry.SkinStorageEntry;

import java.util.ArrayList;
import java.util.List;

public class SkinStorageFile {
    public int version = 1; public long revision = 0; public List<SkinStorageEntry> skins = new ArrayList<>();
}