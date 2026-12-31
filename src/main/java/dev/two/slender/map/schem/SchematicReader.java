package dev.two.slender.map.schem;

import java.io.UncheckedIOException;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public final class SchematicReader {
    private SchematicReader() {
    }

    public static Schematic read(InputStream in) throws IOException {
        DataInputStream dataInputStream = new DataInputStream(new BufferedInputStream(new GZIPInputStream(in)));
        int unsignedByte = dataInputStream.readUnsignedByte();
        if (unsignedByte != 10) {
            throw new IOException("No es NBT: la raíz no es un compuesto");
        } else {
            dataInputStream.readUTF();
            Map<String, Object> compound = compound(dataInputStream);
            Object schematic = compound.get("Schematic");
            if (!(schematic instanceof Map)) {
                throw new IOException("Falta el compuesto 'Schematic' (solo se admite Sponge v3)");
            } else {
                Map tag = (Map)schematic;
                if (num(tag, "Version") != 3) {
                    throw new IOException("Versión de schematic no admitida: " + String.valueOf(tag.get("Version")));
                } else {
                    int width = num(tag, "Width") & '\uffff';
                    int height = num(tag, "Height") & '\uffff';
                    int length = num(tag, "Length") & '\uffff';
                    Object blocks = tag.get("Blocks");
                    if (!(blocks instanceof Map)) {
                        throw new IOException("Faltan los bloques");
                    } else {
                        Map map = (Map)blocks;
                        Object palette = map.get("Palette");
                        if (!(palette instanceof Map)) {
                            throw new IOException("Falta la paleta");
                        } else {
                            Map<?, ?> palette2 = (Map<?, ?>)palette;
                            Object data = map.get("Data");
                            if (!(data instanceof byte[])) {
                                throw new IOException("Faltan los datos de bloques");
                            } else {
                                byte[] a = (byte[])data;
                                String[] texts = new String[palette2.size()];

                                for (Map.Entry<?, ?> entry : palette2.entrySet()) {
                                    int index = ((Number) entry.getValue()).intValue();
                                    if (index < 0 || index >= texts.length || texts[index] != null) {
                                        throw new IOException("Paleta con índices raros: " + index);
                                    }
                                    texts[index] = (String) entry.getKey();
                                }

                                return new Schematic(width, height, length, Arrays.asList(texts), varints(a, width * height * length));
                            }
                        }
                    }
                }
            }
        }
    }

    static int[] varints(byte[] data, int size) throws IOException {
        int[] out = new int[size];
        int n = 0;

        for(int i = 0; i < size; ++i) {
            int n2 = 0;
            int n3 = 0;

            byte b;
            do {
                if (n >= data.length) {
                    throw new IOException("Datos de bloques cortados en la celda " + i);
                }

                b = data[n++];
                n2 |= (b & 127) << n3;
                n3 += 7;
                if (n3 > 28) {
                    throw new IOException("Varint demasiado largo");
                }
            } while((b & 128) != 0);

            out[i] = n2;
        }

        if (n != data.length) {
            throw new IOException("Sobran datos de bloques");
        } else {
            return out;
        }
    }

    private static int num(Map<String, Object> tag, String key) throws IOException {
        Object o = tag.get(key);
        if (o instanceof Number number) {
            return number.intValue();
        } else {
            throw new IOException("Falta " + key);
        }
    }

    private static Map<String, Object> compound(DataInputStream in) throws IOException {
        LinkedHashMap<String, Object> out = new LinkedHashMap<>();

        while(true) {
            int unsignedByte = in.readUnsignedByte();
            if (unsignedByte == 0) {
                return out;
            }

            String utf = in.readUTF();
            out.put(utf, payload(in, unsignedByte));
        }
    }

    private static Object payload(DataInputStream in, int type) throws IOException {
        Object out;
        int size;
        switch (type) {
            case 1:
                out = in.readByte();
                break;
            case 2:
                out = in.readShort();
                break;
            case 3:
                out = in.readInt();
                break;
            case 4:
                out = in.readLong();
                break;
            case 5:
                out = in.readFloat();
                break;
            case 6:
                out = in.readDouble();
                break;
            case 7:
                byte[] a = new byte[length(in)];
                in.readFully(a);
                out = a;
                break;
            case 8:
                out = in.readUTF();
                break;
            case 9:
                int unsignedByte = in.readUnsignedByte();
                size = length(in);
                ArrayList<Object> list = new ArrayList<>(size);

                for(int i = 0; i < size; ++i) {
                    list.add(payload(in, unsignedByte));
                }

                out = list;
                break;
            case 10:
                out = compound(in);
                break;
            case 11:
                int[] a2 = new int[length(in)];

                for(size = 0; size < a2.length; ++size) {
                    a2[size] = in.readInt();
                }

                out = a2;
                break;
            case 12:
                long[] a3 = new long[length(in)];

                for(size = 0; size < a3.length; ++size) {
                    a3[size] = in.readLong();
                }

                out = a3;
                break;
            default:
                throw new IOException("Tipo NBT desconocido: " + type);
        }

        return out;
    }

    private static int length(DataInputStream dataInputStream) throws IOException {
        int n = dataInputStream.readInt();
        if (n < 0) {
            throw new IOException("Longitud negativa en el NBT");
        } else {
            return n;
        }
    }

    public static Schematic resource(String name) {
        try (InputStream in = SchematicReader.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                throw new IllegalStateException("No está en el jar: " + name);
            }
            return read(in);
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer " + name, e);
        }
    }
}
