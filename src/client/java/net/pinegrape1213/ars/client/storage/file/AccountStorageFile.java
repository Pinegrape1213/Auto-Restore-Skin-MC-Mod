package net.pinegrape1213.ars.client.storage.file;

import net.pinegrape1213.ars.client.storage.entry.AccountStorageEntry;

import java.util.ArrayList;
import java.util.List;

public class AccountStorageFile {
    public int version = 1; public long revision = 0; public List<AccountStorageEntry> skins = new ArrayList<>();
}
