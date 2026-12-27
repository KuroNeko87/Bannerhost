// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat;

import java.util.Set;

/** Entry point of an optional module. Loaded by name only, never referenced from the core. */
public interface CompatModule {
    /** Starts the module, checks that what it needs really exists, and returns the capabilities it provides. */
    Set<String> start() throws Exception;
}
