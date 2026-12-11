package prephire;

import com.fasterxml.jackson.databind.node.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.io.*;
import org.bouncycastle.crypto.generators.SCrypt;

final class Accounts {
    static final Path DATA = Path.of(System.getProperty("prephire.data","data")).toAbsolutePath();
    private static final Path FILE = DATA.resolve("users.json");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String METHOD = "scrypt:32768:8:1";
    record Profile(String name,String college,String regNo,String owner) {}
    private static ArrayNode read() throws IOException {
        Files.createDirectories(DATA);
        ArrayNode accounts;
        if (Files.exists(FILE)) {
            accounts = (ArrayNode) Questions.JSON.readTree(FILE.toFile());
        } else {
            Path legacy = Path.of("../prephire (2)/prephire/users.json");
            accounts = Files.exists(legacy) ? (ArrayNode) Questions.JSON.readTree(legacy.toFile())
                    : Questions.JSON.createArrayNode();
        }
        boolean changed = false;
        for (var item:accounts) {
            var account=(ObjectNode)item;
            if (account.path("password").isTextual()) {
                account.put("password_hash",hash(account.remove("password").asText()));
                changed = true;
            }
        }
        if (changed || !Files.exists(FILE)) save(accounts);
        return accounts;
    }
    private static void save(ArrayNode users) throws IOException {
        Path temp=Files.createTempFile(DATA,"accounts-", ".tmp");
        try {
            Questions.JSON.writeValue(temp.toFile(),users);
            Files.move(temp,FILE,StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
        } finally { Files.deleteIfExists(temp); }
    }
    private static byte[] derive(String password,String salt) {
        return SCrypt.generate(password.getBytes(StandardCharsets.UTF_8),salt.getBytes(StandardCharsets.UTF_8),32768,8,1,64);
    }
    private static String hash(String password) {
        byte[] saltBytes=new byte[16];
        RANDOM.nextBytes(saltBytes);
        String salt=HexFormat.of().formatHex(saltBytes);
        return METHOD+"$"+salt+"$"+HexFormat.of().formatHex(derive(password,salt));
    }
    static synchronized boolean register(Map<String,String> fields) throws IOException {
        var users=read();
        for(var u:users) if(fields.get("username").equals(u.path("username").asText())) return false;
        var account=users.addObject();
        for(String key:List.of("name","college","dept","reg_no","username")) account.put(key,fields.get(key));
        account.put("password_hash",hash(fields.get("password")));
        save(users);
        return true;
    }
    static synchronized Profile login(String username,String password) throws IOException {
        var users=read();
        for(var item:users) {
            var u=(ObjectNode)item;
            if(!username.equals(u.path("username").asText())) continue;
            var parts=u.path("password_hash").asText().split("\\$",-1);
            if(parts.length!=3 || !parts[0].equals(METHOD) || !parts[2].matches("[0-9a-f]{128}")) continue;
            if(!MessageDigest.isEqual(derive(password,parts[1]),HexFormat.of().parseHex(parts[2]))) continue;
            if(!u.path("report_owner").asText().matches("[0-9a-f]{32}")) {
                u.put("report_owner",UUID.randomUUID().toString().replace("-",""));
                save(users);
            }
            return new Profile(u.path("name").asText(),u.path("college").asText(),u.path("reg_no").asText(),u.get("report_owner").asText());
        }
        return null;
    }
}
