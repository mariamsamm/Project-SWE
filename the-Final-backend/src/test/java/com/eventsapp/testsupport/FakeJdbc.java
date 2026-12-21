package com.eventsapp.testsupport;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.RowMapper;

import java.lang.reflect.Proxy;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Test helper - a fake database for the services that write their own SQL (JdbcTemplate).
 * No MySQL is needed: a test says "when the SQL contains these words, answer this",
 * and can look at every INSERT / UPDATE / DELETE that the service sent.
 * It does not check that MySQL accepts the SQL itself.
 */
public class FakeJdbc extends JdbcTemplate {

    /** One INSERT / UPDATE / DELETE sent by the service. */
    public record Call(String sql, List<Object> args) {
    }

    private record Rule(String words, Function<List<Object>, Object> answer) {
    }

    private final List<Rule> rules = new ArrayList<>();
    private final List<Call> updates = new ArrayList<>();

    /** When the SQL contains these words, give this answer. A newer rule wins over an older one. */
    public void answer(String words, Object value) {
        answerWith(words, args -> value);
    }

    /** The same, but the answer depends on the values sent with the SQL. */
    public void answerWith(String words, Function<List<Object>, Object> answer) {
        rules.add(0, new Rule(words, answer));
    }

    /** Every INSERT / UPDATE / DELETE whose SQL contains these words. */
    public List<Call> updates(String words) {
        return updates.stream().filter(call -> call.sql().contains(words)).toList();
    }

    // ---------- what the services call ----------

    @Override
    public int update(String sql, Object... args) {
        List<Object> values = Arrays.asList(args);
        updates.add(new Call(oneLine(sql), values));
        Object changedRows = find(sql, values);
        return changedRows == null ? 1 : (Integer) changedRows;
    }

    @Override
    public <T> T queryForObject(String sql, Class<T> type, Object... args) {
        return type.cast(find(sql, Arrays.asList(args)));
    }

    @Override
    public <T> List<T> queryForList(String sql, Class<T> type) {
        return this.<T>list(sql, List.of());
    }

    @Override
    public <T> List<T> queryForList(String sql, Class<T> type, Object... args) {
        return this.<T>list(sql, Arrays.asList(args));
    }

    @Override
    public List<Map<String, Object>> queryForList(String sql, Object... args) {
        return list(sql, Arrays.asList(args));
    }

    @Override
    public void query(String sql, RowCallbackHandler handler, Object... args) {
        try {
            for (Map<String, Object> row : this.<Map<String, Object>>list(sql, Arrays.asList(args))) {
                handler.processRow(resultSet(List.of(row), 0));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public <T> T query(String sql, ResultSetExtractor<T> extractor, Object... args) {
        try {
            return extractor.extractData(resultSet(list(sql, Arrays.asList(args)), -1));
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... args) {
        List<T> result = new ArrayList<>();
        try {
            for (Map<String, Object> row : this.<Map<String, Object>>list(sql, Arrays.asList(args))) {
                result.add(mapper.mapRow(resultSet(List.of(row), 0), result.size()));
            }
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
        return result;
    }

    // ---------- helpers ----------

    private Object find(String sql, List<Object> args) {
        String text = oneLine(sql);
        for (Rule rule : rules) {
            if (text.contains(rule.words())) {
                return rule.answer().apply(args);
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> list(String sql, List<Object> args) {
        Object rows = find(sql, args);
        return rows == null ? List.of() : (List<T>) rows;
    }

    private static String oneLine(String sql) {
        return sql.replaceAll("\\s+", " ").trim();
    }

    /** Rows as column name -> value. A column can also be read by number (1 = the first value of the row). */
    private static ResultSet resultSet(List<Map<String, Object>> rows, int start) {
        int[] at = {start};
        return (ResultSet) Proxy.newProxyInstance(FakeJdbc.class.getClassLoader(), new Class<?>[] {ResultSet.class},
                (proxy, method, args) -> {
                    if (method.getName().equals("next")) {
                        return ++at[0] < rows.size();
                    }
                    if (!method.getName().startsWith("get") || args == null) {
                        throw new UnsupportedOperationException(method.getName());
                    }
                    Map<String, Object> row = rows.get(at[0]);
                    Object value = args[0] instanceof Integer column
                            ? new ArrayList<>(row.values()).get(column - 1)
                            : row.get((String) args[0]);
                    // like real JDBC: NULL read as a number is 0
                    return switch (method.getName()) {
                        case "getLong" -> value == null ? 0L : ((Number) value).longValue();
                        case "getInt" -> value == null ? 0 : ((Number) value).intValue();
                        default -> value;
                    };
                });
    }
}
