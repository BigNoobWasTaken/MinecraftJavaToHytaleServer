package io.github.bignoobwastaken.minecraftjavatohytaleserver.minecraft;

import io.github.bignoobwastaken.minecraftjavatohytaleserver.ModdingConstant;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.Properties;

public class MinecraftServerPropertiesLoader {
    private static final MinecraftServerPropertiesLoader INSTANCE = new MinecraftServerPropertiesLoader();
    //private static final HytaleLogger LOGGER = HytaleLogger.get("MinecraftJavaProperties");

    private MinecraftServerPropertiesLoader() {}

    private final Properties serverProperties = this.loadDefaultProperties();

    private Properties loadDefaultProperties() {
        Properties properties = new Properties();
        properties.setProperty("online-mode", "true");
        properties.setProperty("server.port", "25565");
        properties.setProperty("enforce-secure-profile", "true");
        properties.setProperty("network-compression-threshold", "256");

        File file = new File(ModdingConstant.PATH, "server.properties");
        if (file.exists())
            try (FileInputStream fileInputStream = new FileInputStream(file)) {
                properties.load(fileInputStream);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        else {
            File parent = file.getParentFile();
            if (!parent.exists())
                if (parent.mkdirs())
                    System.out.println("Created new MC Java server.properties parent dir");
            try {
                if (file.createNewFile())
                    System.out.println("Created new MC Java server.properties");
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }

        try (FileOutputStream fileOutputStream = new FileOutputStream(file)) {
            properties.store(fileOutputStream, "MinecraftServerData");
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        return properties;
    }

    public static int getServerPort() {
        return Integer.parseInt(INSTANCE.serverProperties.getProperty("server.port"));
    }

    public static int getNetworkCompressionThreshold() {
        return Integer.parseInt(INSTANCE.serverProperties.getProperty("network-compression-threshold"));
    }

    public static boolean isEnforceSecureProfile() {
        return Boolean.parseBoolean(INSTANCE.serverProperties.getProperty("enforce-secure-profile"));
    }

    public static boolean isOnlineMode() {
        return Boolean.parseBoolean(INSTANCE.serverProperties.getProperty("online-mode"));
    }
}
