package com.mobboost;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;

/**
 * Paper bootstrapper. MobBoost needs no early initialisation, but the
 * descriptor uses the correct {@code bootstrapper:} key (Paper silently
 * ignores the wrong {@code bootstrap:} key), so this class exists to
 * exercise that path.
 */
public class MobBoostBootstrap implements PluginBootstrap {
    @Override
    public void bootstrap(BootstrapContext context) {
        // Nothing to do before the plugin itself enables.
    }
}
