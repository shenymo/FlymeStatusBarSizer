package com.example.flymestatusbarsizer.feature.statusbar;

import android.util.Xml;

import androidx.annotation.StringRes;

import com.example.flymestatusbarsizer.R;
import com.example.flymestatusbarsizer.util.I18n;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Editable representation of the static Vector XML subset rendered by RingerVectorXml. */
public final class VectorDrawableDocument {
    public static final String ANDROID = "http://schemas.android.com/apk/res/android";

    public enum Kind { TEXT, DIMENSION, NUMBER, COLOR, BOOLEAN, ENUM }

    public record AttributeSpec(String name, @StringRes int labelRes, Kind kind,
                                String defaultLiteral, @StringRes int defaultValueRes,
                                String[] choices) {
        public AttributeSpec(String name, @StringRes int labelRes, Kind kind, String defaultValue) {
            this(name, labelRes, kind, defaultValue, 0, new String[0]);
        }

        public AttributeSpec(String name, @StringRes int labelRes, Kind kind, String defaultValue,
                             String[] choices) {
            this(name, labelRes, kind, defaultValue, 0, choices);
        }

        public static AttributeSpec withLocalizedDefault(String name, @StringRes int labelRes,
                                                         Kind kind, @StringRes int defaultValueRes) {
            return new AttributeSpec(name, labelRes, kind, "", defaultValueRes, new String[0]);
        }

        public String label() {
            return I18n.get(labelRes);
        }

        public String defaultValue() {
            return defaultValueRes != 0 ? I18n.get(defaultValueRes) : defaultLiteral;
        }
    }

    private static final Map<String, List<AttributeSpec>> SPECS = specs();
    private static final String AAPT = "http://schemas.android.com/apk/res-auto";
    private static final String[] TAGS = {"vector", "animated-vector", "group", "path", "clip-path",
            "target", "objectAnimator", "set", "propertyValuesHolder", "keyframe", "aapt:attr",
            "gradient", "item"};
    private final Node root;

    private VectorDrawableDocument(Node root) {
        this.root = root;
    }

    public Node root() {
        return root;
    }

    public static List<AttributeSpec> specsFor(String tag) {
        return SPECS.getOrDefault(tag, List.of());
    }

    public static VectorDrawableDocument parse(String xml) {
        if (xml == null || xml.trim().isEmpty()) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_empty));
        }
        try {
            XmlPullParser parser = Xml.newPullParser();
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true);
            parser.setInput(new StringReader(xml));
            ArrayDeque<Node> stack = new ArrayDeque<>();
            Node root = null;
            int paths = 0;
            for (int event = parser.next(); event != XmlPullParser.END_DOCUMENT;
                    event = parser.next()) {
                if (event == XmlPullParser.START_TAG) {
                    String tag = qualifiedTag(parser);
                    if (!isSupportedTag(tag)) {
                        throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_unsupported_tag, tag));
                    }
                    if (parser.getDepth() == 1 && root != null) {
                        throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_single_root));
                    }
                    if (parser.getDepth() > 1 && root == null) {
                        throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_root_vector));
                    }
                    if (root == null && !"vector".equals(tag) && !"animated-vector".equals(tag)) {
                        throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_root_vector_or_animated));
                    }
                    Node node = new Node(tag);
                    List<AttributeSpec> allowed = specsFor(tag);
                    for (int i = 0; i < parser.getAttributeCount(); i++) {
                        String name = parser.getAttributeName(i);
                        String namespace = parser.getAttributeNamespace(i);
                        boolean known = allowed.stream().anyMatch(spec -> spec.name().equals(name));
                        if (!known && !ANDROID.equals(namespace) && !AAPT.equals(namespace)
                                && !namespace.isEmpty()) {
                            throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_unsupported_attr, name));
                        }
                        String value = parser.getAttributeValue(i).trim();
                        node.attributes.put(AAPT.equals(namespace) ? "aapt:" + name : name, value);
                    }
                    if (root == null) {
                        root = node;
                    } else {
                        if (stack.isEmpty() || "path".equals(stack.peek().tag)
                                || "clip-path".equals(stack.peek().tag)) {
                            throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_path_children));
                        }
                        stack.peek().children.add(node);
                    }
                    stack.push(node);
                    if ("path".equals(tag) || "clip-path".equals(tag)) paths++;
                } else if (event == XmlPullParser.END_TAG) {
                    if (stack.isEmpty() || !stack.pop().tag.equals(qualifiedTag(parser))) {
                        throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_nesting, parser.getName()));
                    }
                } else if (event == XmlPullParser.TEXT && !parser.isWhitespace()) {
                    throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_no_text));
                }
            }
            if (root == null || !stack.isEmpty()
                    || (paths == 0 && !"animated-vector".equals(root.tag))) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_incomplete_vector));
            }
            if (!"vector".equals(root.tag) && !"animated-vector".equals(root.tag)) {
                throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_root_vector_or_animated));
            }
            VectorDrawableDocument document = new VectorDrawableDocument(root);
            RingerVectorXml.parse(document.toXml());
            return document;
        } catch (XmlPullParserException | IOException error) {
            throw new IllegalArgumentException(I18n.get(R.string.ed_xml_err_format, error.getMessage()), error);
        }
    }

    public String toXml() {
        StringBuilder result = new StringBuilder();
        appendNode(result, root, 0, true);
        return result.toString();
    }

    private static void appendNode(StringBuilder out, Node node, int depth, boolean root) {
        indent(out, depth).append('<').append(node.tag);
        if (root) {
            out.append(" xmlns:android=\"").append(ANDROID).append('"');
            if (containsAapt(node)) out.append(" xmlns:aapt=\"").append(AAPT).append('"');
        }
        for (Map.Entry<String, String> attribute : node.attributes.entrySet()) {
            String name = attribute.getKey();
            if ("aapt:attr".equals(node.tag) && "name".equals(name)) {
                out.append(" name=\"").append(escape(attribute.getValue())).append('"');
            } else if (name.contains(":")) {
                out.append(' ').append(name).append("=\"").append(escape(attribute.getValue())).append('"');
            } else {
                out.append(" android:").append(name).append("=\"")
                    .append(escape(attribute.getValue())).append('"');
            }
        }
        if (node.children.isEmpty()) {
            out.append(" />\n");
            return;
        }
        out.append(">\n");
        for (Node child : node.children) appendNode(out, child, depth + 1, false);
        indent(out, depth).append("</").append(node.tag).append(">\n");
    }

    private static StringBuilder indent(StringBuilder out, int depth) {
        for (int i = 0; i < depth; i++) out.append("    ");
        return out;
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("\"", "&quot;")
                .replace("<", "&lt;").replace(">", "&gt;");
    }

    private static boolean isSupportedTag(String tag) {
        for (String item : TAGS) if (item.equals(tag)) return true;
        return false;
    }

    private static String qualifiedTag(XmlPullParser parser) {
        String prefix = parser.getPrefix();
        return prefix == null || prefix.isEmpty() ? parser.getName() : prefix + ":" + parser.getName();
    }

    private static boolean containsAapt(Node node) {
        if (node.tag.startsWith("aapt:")) return true;
        for (Node child : node.children) if (containsAapt(child)) return true;
        return false;
    }

    private static Map<String, List<AttributeSpec>> specs() {
        LinkedHashMap<String, List<AttributeSpec>> result = new LinkedHashMap<>();
        result.put("vector", List.of(
                AttributeSpec.withLocalizedDefault("name", R.string.ed_name_hint, Kind.TEXT, R.string.ed_vec_default_icon_name),
                new AttributeSpec("width", R.string.ed_vec_attr_width, Kind.DIMENSION, "24dp"),
                new AttributeSpec("height", R.string.ed_vec_attr_height, Kind.DIMENSION, "24dp"),
                new AttributeSpec("viewportWidth", R.string.ed_vec_attr_vp_width, Kind.NUMBER, "24"),
                new AttributeSpec("viewportHeight", R.string.ed_vec_attr_vp_height, Kind.NUMBER, "24"),
                new AttributeSpec("alpha", R.string.ed_vec_attr_alpha, Kind.NUMBER, "1"),
                new AttributeSpec("tint", R.string.ed_vec_attr_tint, Kind.COLOR, "#FFFFFFFF"),
                new AttributeSpec("tintMode", R.string.ed_vec_attr_tint_mode, Kind.ENUM, "src_in",
                        new String[]{"src_in", "src_over", "src_atop", "multiply", "screen", "add"}),
                new AttributeSpec("autoMirrored", R.string.ed_vec_attr_auto_mirrored, Kind.BOOLEAN, "false")));
        result.put("animated-vector", List.of(
                new AttributeSpec("drawable", R.string.ed_vec_attr_drawable, Kind.TEXT, "")));
        result.put("group", List.of(
                AttributeSpec.withLocalizedDefault("name", R.string.ed_name_hint, Kind.TEXT, R.string.ed_vec_node_group),
                new AttributeSpec("rotation", R.string.ed_vec_attr_rotation, Kind.NUMBER, "0"),
                new AttributeSpec("pivotX", R.string.ed_vec_attr_pivot_x, Kind.NUMBER, "0"),
                new AttributeSpec("pivotY", R.string.ed_vec_attr_pivot_y, Kind.NUMBER, "0"),
                new AttributeSpec("scaleX", R.string.ed_vec_attr_scale_x, Kind.NUMBER, "1"),
                new AttributeSpec("scaleY", R.string.ed_vec_attr_scale_y, Kind.NUMBER, "1"),
                new AttributeSpec("translateX", R.string.ed_vec_attr_translate_x, Kind.NUMBER, "0"),
                new AttributeSpec("translateY", R.string.ed_vec_attr_translate_y, Kind.NUMBER, "0")));
        result.put("path", pathSpecs());
        result.put("clip-path", List.of(
                AttributeSpec.withLocalizedDefault("name", R.string.ed_name_hint, Kind.TEXT, R.string.ed_vec_default_clip_name),
                new AttributeSpec("pathData", R.string.ed_vec_path_data_hint, Kind.TEXT, "M0,0L1,0L1,1Z"),
                new AttributeSpec("fillType", R.string.ed_vec_attr_fill_type, Kind.ENUM, "nonZero",
                        new String[]{"nonZero", "evenOdd"})));
        result.put("aapt:attr", List.of(new AttributeSpec("name", R.string.ed_vec_attr_target_attr, Kind.TEXT, "android:fillColor")));
        result.put("gradient", List.of(
                new AttributeSpec("type", R.string.ed_vec_attr_gradient_type, Kind.ENUM, "linear", new String[]{"linear", "radial", "sweep"}),
                new AttributeSpec("startX", R.string.ed_vec_attr_start_x, Kind.NUMBER, "0"),
                new AttributeSpec("startY", R.string.ed_vec_attr_start_y, Kind.NUMBER, "0"),
                new AttributeSpec("endX", R.string.ed_vec_attr_end_x, Kind.NUMBER, "0"),
                new AttributeSpec("endY", R.string.ed_vec_attr_end_y, Kind.NUMBER, "0"),
                new AttributeSpec("centerX", R.string.ed_vec_attr_center_x, Kind.NUMBER, "0"),
                new AttributeSpec("centerY", R.string.ed_vec_attr_center_y, Kind.NUMBER, "0"),
                new AttributeSpec("gradientRadius", R.string.ed_vec_attr_gradient_radius, Kind.NUMBER, "0"),
                new AttributeSpec("tileMode", R.string.ed_vec_attr_tile_mode, Kind.ENUM, "clamp", new String[]{"clamp", "repeat", "mirror"}),
                new AttributeSpec("startColor", R.string.ed_vec_attr_start_color, Kind.COLOR, "#FFFFFFFF"),
                new AttributeSpec("centerColor", R.string.ed_vec_attr_center_color, Kind.COLOR, "#FFFFFFFF"),
                new AttributeSpec("endColor", R.string.ed_vec_attr_end_color, Kind.COLOR, "#00000000")));
        result.put("item", List.of(
                new AttributeSpec("color", R.string.ed_vec_attr_color, Kind.COLOR, "#FFFFFFFF"),
                new AttributeSpec("offset", R.string.ed_vec_attr_offset, Kind.NUMBER, "0")));
        result.put("target", List.of(
                new AttributeSpec("name", R.string.ed_vec_attr_target_name, Kind.TEXT, ""),
                new AttributeSpec("animation", R.string.ed_vec_attr_animation, Kind.TEXT, "")));
        result.put("objectAnimator", List.of(
                new AttributeSpec("propertyName", R.string.ed_vec_attr_property_name, Kind.TEXT, "alpha"),
                new AttributeSpec("duration", R.string.ed_vec_attr_duration, Kind.NUMBER, "300"),
                new AttributeSpec("startOffset", R.string.ed_vec_attr_start_offset, Kind.NUMBER, "0"),
                new AttributeSpec("repeatCount", R.string.ed_vec_attr_repeat_count, Kind.NUMBER, "0"),
                new AttributeSpec("repeatMode", R.string.ed_vec_attr_repeat_mode, Kind.ENUM, "restart", new String[]{"restart", "reverse"}),
                new AttributeSpec("valueFrom", R.string.ed_vec_attr_value_from, Kind.TEXT, "0"),
                new AttributeSpec("valueTo", R.string.ed_vec_attr_value_to, Kind.TEXT, "1"),
                new AttributeSpec("interpolator", R.string.ed_vec_attr_interpolator, Kind.TEXT, "@android:interpolator/linear")));
        result.put("set", List.of(new AttributeSpec("ordering", R.string.ed_vec_attr_ordering, Kind.ENUM, "together", new String[]{"together", "sequentially"})));
        result.put("propertyValuesHolder", List.of(new AttributeSpec("propertyName", R.string.ed_vec_attr_property_name, Kind.TEXT, "alpha")));
        result.put("keyframe", List.of(
                new AttributeSpec("fraction", R.string.ed_vec_attr_fraction, Kind.NUMBER, "0"),
                new AttributeSpec("value", R.string.ed_vec_attr_keyframe_value, Kind.TEXT, "0"),
                new AttributeSpec("interpolator", R.string.ed_vec_attr_interpolator, Kind.TEXT, "@android:interpolator/linear")));
        return Collections.unmodifiableMap(result);
    }

    private static List<AttributeSpec> pathSpecs() {
        return List.of(
                AttributeSpec.withLocalizedDefault("name", R.string.ed_name_hint, Kind.TEXT, R.string.ed_vec_default_shape_name),
                new AttributeSpec("pathData", R.string.ed_vec_path_data_hint, Kind.TEXT, "M0,0L1,0L1,1Z"),
                new AttributeSpec("fillColor", R.string.ed_vec_attr_fill_color, Kind.COLOR, "#FFFFFFFF"),
                new AttributeSpec("fillAlpha", R.string.ed_vec_attr_fill_alpha, Kind.NUMBER, "1"),
                new AttributeSpec("fillType", R.string.ed_vec_attr_fill_type, Kind.ENUM, "nonZero",
                        new String[]{"nonZero", "evenOdd"}),
                new AttributeSpec("strokeColor", R.string.ed_vec_attr_stroke_color, Kind.COLOR, "#00000000"),
                new AttributeSpec("strokeAlpha", R.string.ed_vec_attr_stroke_alpha, Kind.NUMBER, "1"),
                new AttributeSpec("strokeWidth", R.string.ed_vec_attr_stroke_width, Kind.NUMBER, "0"),
                new AttributeSpec("strokeLineCap", R.string.ed_vec_attr_stroke_line_cap, Kind.ENUM, "butt",
                        new String[]{"butt", "round", "square"}),
                new AttributeSpec("strokeLineJoin", R.string.ed_vec_attr_stroke_line_join, Kind.ENUM, "miter",
                        new String[]{"miter", "round", "bevel"}),
                new AttributeSpec("strokeMiterLimit", R.string.ed_vec_attr_stroke_miter_limit, Kind.NUMBER, "4"),
                new AttributeSpec("trimPathStart", R.string.ed_vec_attr_trim_start, Kind.NUMBER, "0"),
                new AttributeSpec("trimPathEnd", R.string.ed_vec_attr_trim_end, Kind.NUMBER, "1"),
                new AttributeSpec("trimPathOffset", R.string.ed_vec_attr_trim_offset, Kind.NUMBER, "0"));
    }

    public static final class Node {
        private final String tag;
        private final LinkedHashMap<String, String> attributes = new LinkedHashMap<>();
        private final ArrayList<Node> children = new ArrayList<>();

        private Node(String tag) {
            this.tag = tag;
        }

        public String tag() { return tag; }
        public List<Node> children() { return Collections.unmodifiableList(children); }
        public String get(String name) { return attributes.get(name); }
        public boolean has(String name) { return attributes.containsKey(name); }
        public void set(String name, String value) { attributes.put(name, value == null ? "" : value); }
        public void remove(String name) { attributes.remove(name); }
        public List<String> attributeNames() { return List.copyOf(attributes.keySet()); }
    }
}
