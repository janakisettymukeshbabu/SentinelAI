/**
 * Cross-cutting infrastructure shared by every feature module: configuration,
 * security scaffolding, the standard API response envelope, exception
 * handling, base persistence types, and general-purpose utilities.
 *
 * <p>No business/domain logic belongs here - if a class is specific to
 * incidents, assets, compliance, etc., it belongs in that module's own
 * top-level package instead.</p>
 */
package com.sentinelai.backend.common;
