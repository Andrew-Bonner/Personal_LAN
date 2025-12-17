import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

public class JsonParser {
    private static String config_file;

    public JsonParser(String json) {
        config_file = json;
    }

    public String getIP(String node) {
        JsonElement jsonElement = new com.google.gson.JsonParser().parse(config_file);
        JsonObject jsonObject = jsonElement.getAsJsonObject();
        JsonObject nodes = jsonObject.getAsJsonObject("nodes").getAsJsonObject(node);
        return nodes.get("IP").getAsString();
    }

    public String getPort(String node) {
        JsonElement jsonElement = new com.google.gson.JsonParser().parse(config_file);
        JsonObject jsonObject = jsonElement.getAsJsonObject();
        JsonObject nodes = jsonObject.getAsJsonObject("nodes").getAsJsonObject(node);
        return nodes.get("Port").getAsString();
    }

    public static JsonElement getNodeNeighbor(String node) {
        JsonObject jsonObject = new com.google.gson.JsonParser().parse(config_file).getAsJsonObject();
        JsonElement neighborsElement = jsonObject.get("neighbors");
        JsonElement neighbors2Element = jsonObject.get("neighbors2");
        JsonElement neighbors3Element = jsonObject.get("neighbors3");
        JsonObject neighborsObject = neighborsElement.getAsJsonObject();
        JsonObject neighbors2Object = neighbors2Element.getAsJsonObject();
        JsonObject neighbors3Object = neighbors3Element.getAsJsonObject();
        JsonArray neighborArray = new JsonArray();
        if (neighborsElement.isJsonObject()) {
            if (neighborsObject.has(node)) {
                String neighbor = neighborsObject.get(node).getAsString();
                neighborArray.add(neighbor);
                if (neighbors2Object.has(node)) {
                    String neighbor2 = neighbors2Object.get(node).getAsString();
                    neighborArray.add(neighbor2);
                }
                if (neighbors3Object.has(node)) {
                    String neighbor3 = neighbors3Object.get(node).getAsString();
                    neighborArray.add(neighbor3);
                }
                return neighborArray;
            } else {
                System.err.println("Error: Node '" + node + "' not found in neighbors");
                return new JsonArray();
            }
        }
        else if (neighborsElement.isJsonArray()) {
            return neighborsElement.getAsJsonArray();
        } else {
            System.err.println("Error: 'neighbors' is not in a recognizable format");
            return new JsonArray();
        }
    }
}
