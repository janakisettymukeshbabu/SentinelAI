/**
 * Module 3 - Incident Management: CRUD, status/assignment transitions,
 * search/filter/pagination, and statistics for security incidents.
 *
 * <p>Package-by-feature, mirroring the Auth/Asset modules' layout:
 * {@code model} (entity + embedded documents + enums), {@code repository},
 * {@code service}, {@code dto} (request/response), {@code mapper}, and
 * {@code controller}. References the User module (Module 1, read-only via
 * {@code UserService}) to resolve assignee/reporter/note-author, and
 * references Asset ids as plain strings (Module 2 is never queried or
 * depended upon).</p>
 */
package com.sentinelai.backend.incident;
