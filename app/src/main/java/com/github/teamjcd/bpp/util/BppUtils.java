package com.github.teamjcd.bpp.util;

import android.net.Uri;

import java.util.List;
import java.util.Objects;

public abstract class BppUtils {
    public static int parseHex(String hex) throws NumberFormatException {
        return Integer.parseInt(hex, 16);
    }

    public static String formatDeviceClass(int deviceClass) {
        String deviceClassHex = Integer.toHexString(deviceClass);
        return ("000000" + deviceClassHex).substring(deviceClassHex.length());
    }

    /**
     * Public-SDK equivalent of the old hidden Uri.isPathPrefixMatch helper.
     * Requires matching scheme/authority and whole leading path segments.
     */
    public static boolean uriHasPathPrefix(Uri uri, Uri prefix) {
        if (uri == null || prefix == null
                || !Objects.equals(uri.getScheme(), prefix.getScheme())
                || !Objects.equals(uri.getAuthority(), prefix.getAuthority())) {
            return false;
        }

        List<String> actualSegments = uri.getPathSegments();
        List<String> prefixSegments = prefix.getPathSegments();
        if (actualSegments.size() < prefixSegments.size()) {
            return false;
        }

        for (int i = 0; i < prefixSegments.size(); i++) {
            if (!Objects.equals(actualSegments.get(i), prefixSegments.get(i))) {
                return false;
            }
        }
        return true;
    }
}
