package com.samjoshuajs.expensetracker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.samjoshuajs.expensetracker.repository.BudgetRepository;
import com.samjoshuajs.expensetracker.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End to end tests over HTTP: real Spring context, real H2 database, MockMvc
 * standing in for the servlet container. Every endpoint and every error path.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ExpenseTrackerApiIntegrationTest {

    private static final String TXNS = "/api/transactions";
    private static final String BUDGETS = "/api/budgets";
    private static final String REPORTS = "/api/reports";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private BudgetRepository budgetRepository;

    @BeforeEach
    void cleanDatabase() {
        transactionRepository.deleteAll();
        budgetRepository.deleteAll();
    }

    // ---------------------------------------------------------------- helpers

    private long createTransaction(String amount, String type, String category, LocalDate date, String note)
            throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", amount);
        body.put("type", type);
        body.put("category", category);
        body.put("date", date.toString());
        if (note != null) {
            body.put("note", note);
        }
        MvcResult result = mockMvc.perform(post(TXNS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private long createBudget(String category, String month, String limit) throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("category", category);
        body.put("month", month);
        body.put("limit", limit);
        MvcResult result = mockMvc.perform(post(BUDGETS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    // ------------------------------------------------------ transaction tests

    @Test
    @DisplayName("POST /transactions creates one and returns 201 with a Location header")
    void createTransactionReturnsCreated() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", "250.50");
        body.put("type", "EXPENSE");
        body.put("category", "food");
        body.put("date", "2026-12-03");
        body.put("note", "groceries for the week");

        mockMvc.perform(post(TXNS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(TXNS + "/")))
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.amount").value(250.50))
                .andExpect(jsonPath("$.type").value("EXPENSE"))
                .andExpect(jsonPath("$.category").value("Food"))
                .andExpect(jsonPath("$.date").value("2026-12-03"))
                .andExpect(jsonPath("$.note").value("groceries for the week"))
                .andExpect(jsonPath("$.createdAt").value(notNullValue()))
                .andExpect(jsonPath("$.updatedAt").value(notNullValue()));
    }

    @Test
    @DisplayName("POST /transactions rejects missing and invalid fields together")
    void createTransactionRejectsInvalidFields() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", "-5.00");
        body.put("date", LocalDate.now().plusDays(2).toString());

        mockMvc.perform(post(TXNS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.path").value(TXNS))
                .andExpect(jsonPath("$.fieldErrors", hasSize(4)))
                .andExpect(jsonPath("$.fieldErrors[*].field", org.hamcrest.Matchers.hasItems(
                        "amount", "type", "category", "date")));
    }

    @Test
    @DisplayName("POST /transactions rejects an amount with three decimal places")
    void createTransactionRejectsTooManyDecimals() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", "10.005");
        body.put("type", "EXPENSE");
        body.put("category", "Food");
        body.put("date", "2026-12-03");

        mockMvc.perform(post(TXNS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("amount"))
                .andExpect(jsonPath("$.fieldErrors[0].message").value("amount must have at most 2 decimal places"));
    }

    @Test
    @DisplayName("POST /transactions rejects an unknown type")
    void createTransactionRejectsUnknownType() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", "10.00");
        body.put("type", "REFUND");
        body.put("category", "Food");
        body.put("date", "2026-12-03");

        mockMvc.perform(post(TXNS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Malformed request body")));
    }

    @Test
    @DisplayName("POST /transactions rejects malformed JSON")
    void createTransactionRejectsMalformedJson() throws Exception {
        mockMvc.perform(post(TXNS).contentType(MediaType.APPLICATION_JSON).content("{\"amount\": "))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Malformed request body")));
    }

    @Test
    @DisplayName("GET /transactions returns a page sorted by date, newest first")
    void listTransactionsSorted() throws Exception {
        createTransaction("250.00", "EXPENSE", "Food", LocalDate.of(2026, 12, 3), null);
        createTransaction("5000.00", "INCOME", "Salary", LocalDate.of(2026, 12, 1), null);
        createTransaction("120.00", "EXPENSE", "Transport", LocalDate.of(2026, 12, 5), null);

        mockMvc.perform(get(TXNS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(3)))
                .andExpect(jsonPath("$.content[0].category").value("Transport"))
                .andExpect(jsonPath("$.content[1].category").value("Food"))
                .andExpect(jsonPath("$.content[2].category").value("Salary"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(true));
    }

    @Test
    @DisplayName("GET /transactions filters by type")
    void listTransactionsFiltersByType() throws Exception {
        createTransaction("250.00", "EXPENSE", "Food", LocalDate.of(2026, 12, 3), null);
        createTransaction("5000.00", "INCOME", "Salary", LocalDate.of(2026, 12, 1), null);

        mockMvc.perform(get(TXNS).param("type", "INCOME"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].category").value("Salary"));
    }

    @Test
    @DisplayName("GET /transactions filters by category, ignoring case")
    void listTransactionsFiltersByCategory() throws Exception {
        createTransaction("250.00", "EXPENSE", "Food", LocalDate.of(2026, 12, 3), null);
        createTransaction("120.00", "EXPENSE", "Transport", LocalDate.of(2026, 12, 5), null);

        mockMvc.perform(get(TXNS).param("category", "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].category").value("Food"));
    }

    @Test
    @DisplayName("GET /transactions filters by date range")
    void listTransactionsFiltersByDateRange() throws Exception {
        createTransaction("250.00", "EXPENSE", "Food", LocalDate.of(2026, 11, 3), null);
        createTransaction("120.00", "EXPENSE", "Transport", LocalDate.of(2026, 12, 5), null);

        mockMvc.perform(get(TXNS).param("from", "2026-12-01").param("to", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].category").value("Transport"));
    }

    @Test
    @DisplayName("GET /transactions free text search covers the note")
    void listTransactionsSearchesNote() throws Exception {
        createTransaction("250.00", "EXPENSE", "Food", LocalDate.of(2026, 12, 3), "groceries for the week");
        createTransaction("120.00", "EXPENSE", "Transport", LocalDate.of(2026, 12, 5), "metro card top up");

        mockMvc.perform(get(TXNS).param("q", "GROCERIES"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].category").value("Food"));
    }

    @Test
    @DisplayName("GET /transactions paginates")
    void listTransactionsPaginates() throws Exception {
        for (int day = 1; day <= 5; day++) {
            createTransaction(day + "00.00", "EXPENSE", "Category " + day, LocalDate.of(2026, 12, day), null);
        }

        mockMvc.perform(get(TXNS).param("page", "1").param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(2)))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.size").value(2))
                .andExpect(jsonPath("$.totalElements").value(5))
                .andExpect(jsonPath("$.totalPages").value(3))
                .andExpect(jsonPath("$.content[0].category").value("Category 3"));
    }

    @Test
    @DisplayName("GET /transactions rejects an unknown sort field")
    void listTransactionsRejectsUnknownSort() throws Exception {
        mockMvc.perform(get(TXNS).param("sort", "profit"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Cannot sort by 'profit'")));
    }

    @Test
    @DisplayName("GET /transactions rejects an unknown type filter")
    void listTransactionsRejectsUnknownTypeFilter() throws Exception {
        mockMvc.perform(get(TXNS).param("type", "REFUND"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors[0].field").value("type"));
    }

    @Test
    @DisplayName("GET /transactions rejects a date range that runs backwards")
    void listTransactionsRejectsInvertedRange() throws Exception {
        mockMvc.perform(get(TXNS).param("from", "2026-12-31").param("to", "2026-12-01"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("'from' must be on or before 'to'")));
    }

    @Test
    @DisplayName("GET /transactions/{id} returns one and 404s on a miss")
    void getTransaction() throws Exception {
        long id = createTransaction("250.00", "EXPENSE", "Food", LocalDate.of(2026, 12, 3), "note");

        mockMvc.perform(get(TXNS + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.category").value("Food"));

        mockMvc.perform(get(TXNS + "/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("No transaction found with id 9999"));
    }

    @Test
    @DisplayName("PUT /transactions/{id} replaces the transaction")
    void updateTransaction() throws Exception {
        long id = createTransaction("250.00", "EXPENSE", "Food", LocalDate.of(2026, 12, 3), "old note");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("amount", "199.99");
        body.put("type", "INCOME");
        body.put("category", "freelance");
        body.put("date", "2026-12-09");
        body.put("note", "side project");

        mockMvc.perform(put(TXNS + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(199.99))
                .andExpect(jsonPath("$.type").value("INCOME"))
                .andExpect(jsonPath("$.category").value("Freelance"))
                .andExpect(jsonPath("$.note").value("side project"));

        mockMvc.perform(put(TXNS + "/9999").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isNotFound());

        Map<String, Object> invalid = new LinkedHashMap<>();
        invalid.put("amount", "0");
        invalid.put("type", "EXPENSE");
        invalid.put("category", "");
        invalid.put("date", "2026-12-09");

        mockMvc.perform(put(TXNS + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasSize(2)));
    }

    @Test
    @DisplayName("DELETE /transactions/{id} removes it, then 404s, and 404s on a miss")
    void deleteTransaction() throws Exception {
        long id = createTransaction("250.00", "EXPENSE", "Food", LocalDate.of(2026, 12, 3), null);

        mockMvc.perform(delete(TXNS + "/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get(TXNS + "/" + id)).andExpect(status().isNotFound());
        assertThat(transactionRepository.count()).isZero();
        mockMvc.perform(delete(TXNS + "/9999")).andExpect(status().isNotFound());
    }

    // ----------------------------------------------------------- budget tests

    @Test
    @DisplayName("POST /budgets creates one and returns 201 with a Location header")
    void createBudgetReturnsCreated() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("category", "food");
        body.put("month", "2026-12");
        body.put("limit", "500");

        mockMvc.perform(post(BUDGETS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString(BUDGETS + "/")))
                .andExpect(jsonPath("$.id").value(notNullValue()))
                .andExpect(jsonPath("$.category").value("Food"))
                .andExpect(jsonPath("$.month").value("2026-12"))
                .andExpect(jsonPath("$.limit").value(500.00));
    }

    @Test
    @DisplayName("POST /budgets refuses a duplicate category and month with 409")
    void createBudgetRefusesDuplicate() throws Exception {
        createBudget("Food", "2026-12", "500");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("category", "food");
        body.put("month", "2026-12");
        body.put("limit", "600");

        mockMvc.perform(post(BUDGETS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(containsString("already exists")));
    }

    @Test
    @DisplayName("POST /budgets validates the payload")
    void createBudgetValidates() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("category", "");
        body.put("month", "2026-12");
        body.put("limit", "0");

        mockMvc.perform(post(BUDGETS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors", hasSize(2)));
    }

    @Test
    @DisplayName("POST /budgets rejects a month that is not yyyy-MM")
    void createBudgetRejectsBadMonth() throws Exception {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("category", "Food");
        body.put("month", "December 2026");
        body.put("limit", "500");

        mockMvc.perform(post(BUDGETS).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("Malformed request body")));
    }

    @Test
    @DisplayName("GET /budgets shows spending, what is left and overspend")
    void listBudgetsWithSpending() throws Exception {
        createTransaction("300.00", "EXPENSE", "Food", LocalDate.of(2026, 12, 3), null);
        createTransaction("120.00", "EXPENSE", "Transport", LocalDate.of(2026, 12, 5), null);
        createTransaction("80.00", "EXPENSE", "Food", LocalDate.of(2026, 11, 30), null);
        createBudget("Food", "2026-12", "500");
        createBudget("Transport", "2026-12", "100");

        mockMvc.perform(get(BUDGETS).param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].category").value("Food"))
                .andExpect(jsonPath("$[0].spent").value(300.00))
                .andExpect(jsonPath("$[0].remaining").value(200.00))
                .andExpect(jsonPath("$[0].overBudget").value(false))
                .andExpect(jsonPath("$[1].category").value("Transport"))
                .andExpect(jsonPath("$[1].remaining").value(-20.00))
                .andExpect(jsonPath("$[1].overBudget").value(true))
                .andExpect(jsonPath("$[1].overBy").value(20.00));
    }

    @Test
    @DisplayName("GET /budgets rejects a month that is not yyyy-MM")
    void listBudgetsRejectsBadMonth() throws Exception {
        mockMvc.perform(get(BUDGETS).param("month", "12-2026"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("yyyy-MM")));
    }

    @Test
    @DisplayName("GET /budgets/{id} returns one and 404s on a miss")
    void getBudget() throws Exception {
        long id = createBudget("Food", "2026-12", "500");

        mockMvc.perform(get(BUDGETS + "/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.category").value("Food"));

        mockMvc.perform(get(BUDGETS + "/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("No budget found with id 9999"));
    }

    @Test
    @DisplayName("PUT /budgets/{id} raises the limit")
    void updateBudget() throws Exception {
        long id = createBudget("Food", "2026-12", "500");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("category", "Food");
        body.put("month", "2026-12");
        body.put("limit", "650");

        mockMvc.perform(put(BUDGETS + "/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.limit").value(650.00));

        mockMvc.perform(put(BUDGETS + "/9999").contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /budgets/{id} removes it, then 404s, and 404s on a miss")
    void deleteBudget() throws Exception {
        long id = createBudget("Food", "2026-12", "500");

        mockMvc.perform(delete(BUDGETS + "/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(get(BUDGETS + "/" + id)).andExpect(status().isNotFound());
        assertThat(budgetRepository.count()).isZero();
        mockMvc.perform(delete(BUDGETS + "/9999")).andExpect(status().isNotFound());
    }

    // ----------------------------------------------------------- report tests

    @Test
    @DisplayName("GET /reports/monthly returns totals, breakdown and budget comparison")
    void monthlyReport() throws Exception {
        createTransaction("5000.00", "INCOME", "Salary", LocalDate.of(2026, 12, 1), "monthly pay");
        createTransaction("300.00", "EXPENSE", "Food", LocalDate.of(2026, 12, 3), null);
        createTransaction("120.00", "EXPENSE", "Transport", LocalDate.of(2026, 12, 5), null);
        createTransaction("999.00", "EXPENSE", "Food", LocalDate.of(2026, 11, 20), "last month");
        createBudget("Food", "2026-12", "500");
        createBudget("Transport", "2026-12", "100");

        mockMvc.perform(get(REPORTS + "/monthly").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.month").value("2026-12"))
                .andExpect(jsonPath("$.totalIncome").value(5000.00))
                .andExpect(jsonPath("$.totalExpenses").value(420.00))
                .andExpect(jsonPath("$.net").value(4580.00))
                .andExpect(jsonPath("$.transactionCount").value(3))
                .andExpect(jsonPath("$.spendingByCategory", hasSize(2)))
                .andExpect(jsonPath("$.spendingByCategory[0].category").value("Food"))
                .andExpect(jsonPath("$.spendingByCategory[0].total").value(300.00))
                .andExpect(jsonPath("$.spendingByCategory[1].category").value("Transport"))
                .andExpect(jsonPath("$.budgetVsActual", hasSize(2)))
                .andExpect(jsonPath("$.budgetVsActual[0].category").value("Food"))
                .andExpect(jsonPath("$.budgetVsActual[0].remaining").value(200.00))
                .andExpect(jsonPath("$.budgetVsActual[1].overBudget").value(true))
                .andExpect(jsonPath("$.budgetVsActual[1].overBy").value(20.00));
    }

    @Test
    @DisplayName("GET /reports/monthly on a quiet month returns zeros, not nulls")
    void monthlyReportEmpty() throws Exception {
        mockMvc.perform(get(REPORTS + "/monthly").param("month", "2025-01"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(0.00))
                .andExpect(jsonPath("$.totalExpenses").value(0.00))
                .andExpect(jsonPath("$.net").value(0.00))
                .andExpect(jsonPath("$.transactionCount").value(0))
                .andExpect(jsonPath("$.spendingByCategory", hasSize(0)))
                .andExpect(jsonPath("$.budgetVsActual", hasSize(0)));
    }

    @Test
    @DisplayName("GET /reports/monthly rejects a month that is not yyyy-MM")
    void monthlyReportRejectsBadMonth() throws Exception {
        mockMvc.perform(get(REPORTS + "/monthly").param("month", "2026-13"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(containsString("yyyy-MM")));
    }

    @Test
    @DisplayName("GET /reports/monthly defaults to the current month")
    void monthlyReportDefaultsToCurrentMonth() throws Exception {
        createTransaction("1000.00", "INCOME", "Salary", LocalDate.now(), null);

        mockMvc.perform(get(REPORTS + "/monthly"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(1000.00));
    }

    // ------------------------------------------------------------- misc tests

    @Test
    @DisplayName("An unknown path returns 404, not 500")
    void unknownPathReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/nothing-here")).andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("An unsupported method returns 405")
    void unsupportedMethodReturns405() throws Exception {
        mockMvc.perform(delete(TXNS)).andExpect(status().isMethodNotAllowed());
    }
}
