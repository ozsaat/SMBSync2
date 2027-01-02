package com.sentaroh.android.SMBSync2;

import android.content.Context;
import com.sentaroh.android.Utilities.NotifyEvent;
import org.junit.Test;
import static org.junit.Assert.*;

public class EditorSessionTest {
    private final EditorSession session = new EditorSession();
    private String draft = "unsaved";
    private int errors;

    private NotifyEvent picker() {
        return listen(session.newPicker());
    }

    private NotifyEvent listen(NotifyEvent event) {
        event.setListener(new NotifyEvent.NotifyEventListener() {
            @Override public void positiveResponse(Context context, Object[] values) {
                assertNull(context);
                draft = (String) values[0];
            }
            @Override public void negativeResponse(Context context, Object[] values) {
                errors++;
            }
        });
        return event;
    }

    @Test public void detachedAndReplacedViewsRejectBothReplies() {
        session.startView();
        NotifyEvent stale = picker();
        session.endView(true);
        stale.notifyToListener(true, null);
        stale.notifyToListener(false, null);
        session.startView();
        stale.notifyToListener(true, new Object[]{"old"});
        stale.notifyToListener(false, null);
        assertEquals("unsaved", draft);
        assertEquals(0, errors);
        NotifyEvent live = picker();
        live.notifyToListener(true, new Object[]{"selected"});
        assertEquals("selected", draft);
    }

    @Test public void replacementAndSheetCloseRetireRequestsWithinOneView() {
        session.startView();
        NotifyEvent master = picker();
        NotifyEvent target = picker();
        master.notifyToListener(true, null);
        target.notifyToListener(false, null);
        assertEquals(1, errors);
        NotifyEvent late = picker();
        session.cancelRequest();
        late.notifyToListener(true, null);
        late.notifyToListener(false, null);
        assertEquals(1, errors);
        assertEquals("unsaved", draft);
    }

    @Test public void retainedConfirmationCanAnswerOnlyInTheSameEdit() {
        session.startView();
        NotifyEvent cancel = listen(session.newConfirmation());
        session.endView(true);
        cancel.notifyToListener(false, null);
        assertEquals(0, errors);
        session.startView();
        cancel.notifyToListener(false, null);
        assertEquals(1, errors);

        NotifyEvent old = listen(session.newConfirmation());
        session.endView(false);
        session.startView();
        old.notifyToListener(true, null);
        assertEquals("unsaved", draft);
    }

    @Test public void duplicateRepliesCannotConsumeTheNextRequest() {
        session.startView();
        NotifyEvent first = picker();
        first.notifyToListener(true, new Object[]{"first"});
        first.notifyToListener(true, null);
        NotifyEvent next = picker();
        first.notifyToListener(false, null);
        next.notifyToListener(true, new Object[]{"next"});
        assertEquals("next", draft);
        assertEquals(0, errors);
    }
}
