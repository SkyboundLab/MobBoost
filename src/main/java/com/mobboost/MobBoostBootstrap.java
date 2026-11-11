package com.mobboost;

import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;

// Paper bootstrapper. Nothing to do before enable, but the descriptor must
// use the "bootstrapper:" key (Paper silently ignores "bootstrap:"), so this
// class exists to exercise that path.
public class MobBoostBootstrap implements PluginBootstrap {
    @Override
    public void bootstrap(BootstrapContext context) {
        // Nothing to do before the plugin itself enables.
    }
}
