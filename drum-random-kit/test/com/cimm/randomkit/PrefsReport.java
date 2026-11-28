package com.cimm.randomkit;
public final class PrefsReport {
    public static void main(String[] a) {
        System.out.println("prefs: " + PrefsFile.newestPrefs());
        System.out.println("sample folders: " + PrefsFile.sampleFolders());
    }
}
