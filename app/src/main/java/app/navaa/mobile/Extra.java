package app.navaa.mobile;

import android.content.Context;
import android.net.*;

final class Extra {
    static String networks(Context c) {
        ConnectivityManager manager = c.getSystemService(ConnectivityManager.class);
        StringBuilder text = new StringBuilder();
        for (Network network : manager.getAllNetworks()) {
            NetworkCapabilities caps = manager.getNetworkCapabilities(network);
            LinkProperties link = manager.getLinkProperties(network);
            if (caps == null || link == null) continue;
            if (network.equals(manager.getActiveNetwork())) text.append("●  ");
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) text.append("Wi-Fi ");
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) text.append("SIM ");
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) text.append("Ethernet ");
            if (caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) text.append("VPN ");
            text.append(link.getInterfaceName()).append("\n");
            for (LinkAddress address : link.getLinkAddresses()) {
                text.append(address.getAddress().getHostAddress()).append("\n");
            }
        }
        return text.length() == 0 ? "—" : text.toString().trim();
    }
}
