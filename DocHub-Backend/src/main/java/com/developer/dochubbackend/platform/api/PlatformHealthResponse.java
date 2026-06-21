package com.developer.dochubbackend.platform.api;

import java.time.Instant;

record PlatformHealthResponse(String status, Instant checkedAt) {
}
