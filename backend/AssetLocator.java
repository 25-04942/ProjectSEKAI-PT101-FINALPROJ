package backend;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Locates bundled asset folders (sounds, images, models) relative to the working directory or program location. */
public final class AssetLocator {

    private AssetLocator() {}

    /** Returns candidate root directories: the working directory and the code source directory. */
    public static List<File> searchRoots() {
        List<File> roots = new ArrayList<>();
        roots.add(new File(System.getProperty("user.dir")));
        try {
            File code = new File(AssetLocator.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            roots.add(code.isDirectory() ? code : code.getParentFile());
        } catch (Exception ignored) { }
        return roots;
    }

    /** Looks for folder/filename next to the program or in the working directory; returns null if missing. */
    public static File findIn(String folder, String filename) {
        for (File root : searchRoots()) {
            File candidate = new File(new File(root, folder), filename);
            if (candidate.isFile()) return candidate;
        }
        return null;
    }
}
