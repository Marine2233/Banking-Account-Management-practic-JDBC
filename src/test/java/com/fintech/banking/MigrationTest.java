package com.fintech.banking;

import com.fintech.banking.config.DatabaseConfig;
import org.junit.Test;

public class  MigrationTest{
    @Test
   public void shouldMigrateTestDatabase() {
        DatabaseConfig.migrate();
    }
}
