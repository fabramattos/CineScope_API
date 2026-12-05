package br.com.cinescope.api.entity;

/**
 * Defines whether a streaming platform can be subscribed independently (STANDALONE)
 * or requires an existing base platform subscription such as Prime Video or Globoplay (ADDON).
 */
public enum AccessType {
    STANDALONE,
    ADDON
}
