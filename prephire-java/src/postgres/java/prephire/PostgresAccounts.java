package prephire;

import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Entity
@Table(name = "prephire_accounts")
class StoredAccount {
    @Id String username;
    String name;
    String college;
    String dept;
    String regNo;
    String passwordHash;
    String reportOwner;

    protected StoredAccount() {}
}

interface AccountRepository extends CrudRepository<StoredAccount, String> {
    @Modifying
    @Query(value = """
            INSERT INTO prephire_accounts (username, name, college, dept, reg_no, password_hash, report_owner)
            VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7)
            ON CONFLICT (username) DO NOTHING
            """, nativeQuery = true)
    int insert(String username, String name, String college, String dept,
               String regNo, String passwordHash, String reportOwner);
}

@Service
@Transactional
class PostgresAccounts implements Accounts.Database {
    private final AccountRepository repository;

    PostgresAccounts(AccountRepository repository) {
        this.repository = repository;
    }

    @Override
    public void importAccounts(ArrayNode existing) {
        for (var account : existing) {
            if (!insert((ObjectNode) account)) {
                var stored = repository.findById(account.required("username").asText()).orElseThrow();
                if (!stored.reportOwner.equals(account.required("report_owner").asText())) {
                    throw new IllegalStateException("Account import stopped. A username has a different report owner.");
                }
            }
        }
    }

    @Override
    public boolean insert(ObjectNode user) {
        return repository.insert(user.required("username").asText(), user.path("name").asText(),
                user.path("college").asText(), user.path("dept").asText(), user.path("reg_no").asText(),
                user.required("password_hash").asText(), user.required("report_owner").asText()) == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public ObjectNode find(String username) {
        return repository.findById(username).map(account -> Questions.JSON.createObjectNode()
                .put("name", account.name).put("college", account.college).put("reg_no", account.regNo)
                .put("password_hash", account.passwordHash).put("report_owner", account.reportOwner))
                .orElse(null);
    }
}
