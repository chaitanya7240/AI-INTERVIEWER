package prephire;

import com.fasterxml.jackson.databind.node.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;
import java.io.*;
import org.bouncycastle.crypto.generators.SCrypt;
import org.springframework.stereotype.Component;

@Component
final class Accounts {
    static final Path DATA = Path.of(System.getProperty("prephire.data","data")).toAbsolutePath();
    private static final Path FILE = DATA.resolve("users.json");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String METHOD = "scrypt:32768:8:1";
    record Profile(String name,String college,String regNo,String owner) implements Serializable {
        @Serial private static final long serialVersionUID = 1L;
    }
    interface Database {
        void importAccounts(ArrayNode existing);
        boolean insert(ObjectNode account);
        ObjectNode find(String username);
    }

    private final Optional<Database> database;

    Accounts(Optional<Database> database) throws IOException {
        this.database = database;
        if (database.isPresent() && Files.isRegularFile(FILE)) {
            database.get().importAccounts(read());
        }
    }

    private static String newOwner() {
        return UUID.randomUUID().toString().replace("-", "");
    }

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
            if (!account.path("report_owner").asText().matches("[0-9a-f]{32}")) {
                account.put("report_owner", newOwner());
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
    synchronized boolean register(Map<String,String> fields) throws IOException {
        var account=Questions.JSON.createObjectNode();
        for(String key:List.of("name","college","dept","reg_no","username")) account.put(key,fields.get(key));
        account.put("password_hash",hash(fields.get("password")));
        account.put("report_owner", newOwner());
        if (database.isPresent()) return database.get().insert(account);
        var users=read();
        for(var u:users) if(fields.get("username").equals(u.path("username").asText())) return false;
        users.add(account);
        save(users);
        return true;
    }
    private ObjectNode find(String username) throws IOException {
        if (database.isPresent()) return database.get().find(username);
        for (var user : read()) {
            if (username.equals(user.path("username").asText())) return (ObjectNode) user;
        }
        return null;
    }

    synchronized Profile login(String username,String password) throws IOException {
        var user = find(username);
        if (user == null) return null;
        var parts = user.path("password_hash").asText().split("\\$", -1);
        if (parts.length != 3 || !parts[0].equals(METHOD) || !parts[2].matches("[0-9a-f]{128}")) return null;
        if (!MessageDigest.isEqual(derive(password, parts[1]), HexFormat.of().parseHex(parts[2]))) return null;
        String owner = user.path("report_owner").asText();
        if (!owner.matches("[0-9a-f]{32}")) return null;
        return new Profile(user.path("name").asText(), user.path("college").asText(),
                user.path("reg_no").asText(), owner);
    }
}
