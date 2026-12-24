package app.navaa.mobile;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;

// Loopback only. No redirects, no proxy, no persistent token or traffic data.
final class PcLink {
    static String read(String code) throws IOException {
        if (!code.matches("[0-9]{10}")) throw new IOException("Invalid code");
        HttpURLConnection c=(HttpURLConnection)new URL("http://127.0.0.1:18762/v1/status").openConnection(Proxy.NO_PROXY);
        try {
            c.setUseCaches(false);
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(1400);
            c.setReadTimeout(1800);
            c.setRequestProperty("X-Navaa",code);
            if(c.getResponseCode()!=200) throw new IOException("Connection refused");
            try(InputStream in=c.getInputStream()){
                byte[] buf=new byte[4096];int n=0,r;
                while(n<buf.length&&(r=in.read(buf,n,buf.length-n))>0)n+=r;
                if(n==buf.length)throw new IOException("Invalid length");
                return new String(buf,0,n,StandardCharsets.UTF_8);
            }
        }finally{ c.disconnect(); }
    }
}
