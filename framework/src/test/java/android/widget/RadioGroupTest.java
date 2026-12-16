package android.widget;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import android.content.Context;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tartine.fw.AppResources;
import tartine.fw.FakeAppResourceHost;
import tartine.fw.XmlNode;

/**
 * {@code android:checkedButton} selects a child at inflation time (AOSP
 * {@code RadioGroup} reads it in the constructor and applies it in
 * {@code onFinishInflate}), and checking one child clears the others.
 */
class RadioGroupTest {

    private static final int LAYOUT = 0x7F030000;
    private static final int ATTR_ID = 0x010100D0;
    private static final int ATTR_CHECKED_BUTTON = 0x01010148;
    private static final String ANDROID =
            "http://schemas.android.com/apk/res/android";
    private static final int FIRST_ID = 0x7F0C0001;
    private static final int SECOND_ID = 0x7F0C0002;

    private final FakeAppResourceHost host = new FakeAppResourceHost();

    @BeforeEach
    void installHost() {
        AppResources.install(host);
    }

    @AfterEach
    void clearHost() {
        AppResources.install(null);
    }

    @Test
    void checkedButtonAttributeSelectsThatChild() {
        host.putDocument(LAYOUT, radioGroup(FIRST_ID,
                radioButton(SECOND_ID), radioButton(FIRST_ID)));

        RadioGroup group = (RadioGroup) new LayoutInflater(new Context())
                .inflate(LAYOUT, null);

        assertEquals(FIRST_ID, group.getCheckedRadioButtonId(),
                "android:checkedButton picks its referenced child");
        assertTrue(((RadioButton) group.findViewById(FIRST_ID)).isChecked(),
                "the referenced child starts checked");
        assertFalse(((RadioButton) group.findViewById(SECOND_ID)).isChecked(),
                "its sibling stays unchecked");
    }

    @Test
    void checkingChildClearsTheOthers() {
        host.putDocument(LAYOUT, radioGroup(0,
                radioButton(FIRST_ID), radioButton(SECOND_ID)));
        RadioGroup group = (RadioGroup) new LayoutInflater(new Context())
                .inflate(LAYOUT, null);

        group.check(FIRST_ID);
        group.check(SECOND_ID);

        assertEquals(SECOND_ID, group.getCheckedRadioButtonId());
        assertFalse(((RadioButton) group.findViewById(FIRST_ID)).isChecked());
        assertTrue(((RadioButton) group.findViewById(SECOND_ID)).isChecked());
    }

    @Test
    void clearCheckLeavesNothingSelected() {
        host.putDocument(LAYOUT, radioGroup(0,
                radioButton(FIRST_ID), radioButton(SECOND_ID)));
        RadioGroup group = (RadioGroup) new LayoutInflater(new Context())
                .inflate(LAYOUT, null);
        group.check(FIRST_ID);

        group.clearCheck();

        assertEquals(View.NO_ID, group.getCheckedRadioButtonId());
        assertFalse(((RadioButton) group.findViewById(FIRST_ID)).isChecked());
    }

    private static XmlNode radioGroup(int checkedId, XmlNode... children) {
        List<XmlNode.Attribute> attrs = checkedId == 0 ? List.of()
                : List.of(reference("checkedButton", ATTR_CHECKED_BUTTON,
                        checkedId));
        return new XmlNode(null, "android.widget.RadioGroup", attrs,
                List.of(children));
    }

    private static XmlNode radioButton(int id) {
        return new XmlNode(null, "android.widget.RadioButton",
                List.of(reference("id", ATTR_ID, id)), List.of());
    }

    private static XmlNode.Attribute reference(String name, int resourceId,
            int data) {
        return new XmlNode.Attribute(ANDROID, name, resourceId,
                TypedValue.TYPE_REFERENCE, data, null);
    }
}
