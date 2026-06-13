package com.example.provider;

/**
 * Dashboard data provider interface.
 * Synchronous call — returns the rendered dashboard payload
 * for the requested section.
 */
interface IProviderService {
    String loadDashboard(String section);
}
