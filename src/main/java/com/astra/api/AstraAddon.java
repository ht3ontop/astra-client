package com.astra.api;

/**
 * An add-on for Astra: a separate mod that lists this class under the entrypoint "astra-addon" in its
 * fabric.mod.json. Astra calls {@link #init()} once at start, after its own setup.
 */
public interface AstraAddon {
   void init();
}
