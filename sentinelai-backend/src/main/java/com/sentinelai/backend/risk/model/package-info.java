/**
 * The {@code Risk} entity, its embedded documents ({@code RiskTreatment},
 * {@code RiskPrediction}), and every enum backing their fields - each
 * mirroring the corresponding frontend union type in
 * {@code src/types/risk.types.ts} exactly. {@code RiskPrediction} is plain,
 * client-settable data - no AI computation is performed by this module.
 */
package com.sentinelai.backend.risk.model;
