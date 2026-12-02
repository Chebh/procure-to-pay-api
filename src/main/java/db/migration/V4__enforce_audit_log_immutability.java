package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Statement;

public class V4__enforce_audit_log_immutability extends BaseJavaMigration {
	@Override
	public void migrate(Context context) throws Exception {
		if (!"PostgreSQL".equals(context.getConnection().getMetaData().getDatabaseProductName())) {
			return;
		}
		try (Statement statement = context.getConnection().createStatement()) {
			statement.execute("""
					CREATE FUNCTION reject_audit_log_mutation() RETURNS trigger AS $$
					BEGIN
					    RAISE EXCEPTION 'audit log records are immutable';
					END;
					$$ LANGUAGE plpgsql
					""");
			statement.execute("""
					CREATE TRIGGER audit_logs_are_immutable
					BEFORE UPDATE OR DELETE ON audit_logs
					FOR EACH ROW EXECUTE FUNCTION reject_audit_log_mutation()
					""");
		}
	}
}
