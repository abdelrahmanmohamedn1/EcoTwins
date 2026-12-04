package com.ecotwins.demo.source;

import com.ecotwins.demo.model.SecurityEventView;

import java.util.List;

/** Read-only security event source. */
public interface SecurityViewSource {

    List<SecurityEventView> events();
}
