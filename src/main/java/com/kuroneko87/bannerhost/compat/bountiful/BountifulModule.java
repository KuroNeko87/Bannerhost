// SPDX-License-Identifier: GPL-3.0-only
package com.kuroneko87.bannerhost.compat.bountiful;

import com.kuroneko87.bannerhost.compat.CompatModule;

import java.util.Set;

/** Only reports that the version is known. The work is done by one mixin. */
public final class BountifulModule implements CompatModule {
    @Override public Set<String> start() { return Set.of("bounty_credit"); }
}
