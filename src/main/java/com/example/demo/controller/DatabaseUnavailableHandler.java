package com.example.demo.controller;

import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.transaction.TransactionException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.ConnectException;
import java.sql.SQLException;
import java.sql.SQLTransientConnectionException;

@RestControllerAdvice
public class DatabaseUnavailableHandler {

    static final String DETAIL = "The database is currently unavailable. Please try again later.";

    private static final String CLOSED_CONNECTION_MESSAGE = "Connection is closed";

    @ExceptionHandler({DataAccessException.class, TransactionException.class})
    public ResponseEntity<ProblemDetail> handleDatabaseFailure(RuntimeException ex) {
        if (!isDatabaseUnavailable(ex)) {
            throw ex;
        }
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, DETAIL);
        problem.setTitle("Database Unavailable");
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(problem);
    }

    // Connection failures: Spring's dedicated types, pool timeouts, refused sockets,
    // SQLExceptions in the "08" (connection exception) class, or PostgreSQL's
    // "57P" codes for a server that is shutting down or not yet accepting connections.
    // HikariCP closes a broken connection, so a failed rollback afterwards reports only
    // "Connection is closed" without an SQL state.
    static boolean isDatabaseUnavailable(Throwable ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof CannotCreateTransactionException
                    || cause instanceof DataAccessResourceFailureException
                    || cause instanceof SQLTransientConnectionException
                    || cause instanceof ConnectException) {
                return true;
            }
            if (cause instanceof SQLException sqlException
                    && (isConnectionState(sqlException.getSQLState())
                    || CLOSED_CONNECTION_MESSAGE.equals(sqlException.getMessage()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isConnectionState(String sqlState) {
        return sqlState != null && (sqlState.startsWith("08") || sqlState.startsWith("57P"));
    }
}
