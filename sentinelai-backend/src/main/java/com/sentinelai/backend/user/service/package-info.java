/**
 * {@code UserService}/{@code UserServiceImpl}: user lookups, login
 * bookkeeping (last-login timestamp, failed-attempt counting, lockout), and
 * password updates. Deliberately narrow - full user administration belongs
 * to a future Administration module.
 */
package com.sentinelai.backend.user.service;
