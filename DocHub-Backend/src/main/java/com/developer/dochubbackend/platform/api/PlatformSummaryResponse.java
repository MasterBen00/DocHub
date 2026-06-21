package com.developer.dochubbackend.platform.api;

import java.util.List;

record PlatformSummaryResponse(String product, String version, String phase, List<String> modules) {
}
