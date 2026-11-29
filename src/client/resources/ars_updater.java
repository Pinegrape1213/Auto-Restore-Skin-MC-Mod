
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

public class ars_updater {
    public static void main(String[] args) throws Exception {
        Path currentJar = Path.of(args[0]);
        Path downloadedJar = Path.of(args[1]);
        long minecraftPid = Long.parseLong(args[2]);
        Path updaterFile = Path.of(args[3]);

        // Wait for Minecraft to exit.
        while (ProcessHandle.of(minecraftPid)
                .map(ProcessHandle::isAlive)
                .orElse(false)) {
            Thread.sleep(1000);
        }

        boolean replaced = false;

        // Retry in case Windows is still releasing the JAR file.
        for (int attempt = 0; attempt < 120; attempt++) {
            try {
                Files.move(
                        downloadedJar,
                        currentJar,
                        StandardCopyOption.REPLACE_EXISTING
                );

                replaced = true;
                break;
            } catch (Exception e) {
                Thread.sleep(1000);
            }
        }

        if (replaced) {
            Files.deleteIfExists(downloadedJar);
            Files.deleteIfExists(updaterFile);
        }
    }
}
