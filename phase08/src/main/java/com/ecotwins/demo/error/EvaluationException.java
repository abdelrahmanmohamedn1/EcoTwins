package com.ecotwins.demo.error;

/** Evaluation could not be produced honestly. */
public class EvaluationException extends DemoException {
    public EvaluationException(String message) { super(message); }
    public EvaluationException(String message, Throwable cause) { super(message, cause); }
}
