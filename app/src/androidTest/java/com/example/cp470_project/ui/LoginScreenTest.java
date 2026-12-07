package com.example.cp470_project.ui;

import android.view.View;

import androidx.test.core.app.ActivityScenario;
import androidx.test.espresso.matcher.ViewMatchers.Visibility;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.example.cp470_project.MainActivity;
import com.example.cp470_project.R;
import com.example.cp470_project.auth.LoginActivity;
import com.example.cp470_project.auth.UserStore;
import com.example.cp470_project.model.User;

import org.hamcrest.Matcher;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.Espresso.pressBack;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withEffectiveVisibility;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static com.example.cp470_project.ui.TestSupport.context;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;

/** Sign in, sign up, sign out and editing the profile. Accounts live in SharedPreferences. */
@RunWith(AndroidJUnit4.class)
public class LoginScreenTest {

    @Before
    public void setUp() {
        TestSupport.resetDatabase();
        TestSupport.resetAccounts(); // only the demo account exists, nobody signed in
    }

    /** Visible, even if scrolled out of view (unlike isDisplayed). */
    private static Matcher<View> shown() {
        return withEffectiveVisibility(Visibility.VISIBLE);
    }

    private static UserStore store() {
        return new UserStore(context());
    }

    private static void type(int fieldId, String text) {
        onView(withId(fieldId)).perform(scrollTo(), replaceText(text), closeSoftKeyboard());
    }

    @Test
    public void wrongPasswordShowsErrorAndStaysSignedOut() {
        ActivityScenario.launch(LoginActivity.class);
        type(R.id.input_username, "demo");
        type(R.id.input_password, "wrong-password");
        onView(withId(R.id.btn_login)).perform(scrollTo(), click());

        onView(withText(R.string.login_error_wrong)).check(matches(shown()));
        assertFalse(store().isLoggedIn());
    }

    @Test
    public void emptyFieldsShowErrors() {
        ActivityScenario.launch(LoginActivity.class);
        onView(withId(R.id.btn_login)).perform(scrollTo(), click());

        onView(withText(R.string.auth_error_username_empty)).check(matches(shown()));
        onView(withText(R.string.auth_error_password_empty)).check(matches(shown()));
    }

    @Test
    public void demoAccountSignsInAndGreetsUser() {
        ActivityScenario.launch(LoginActivity.class);
        onView(withId(R.id.btn_use_demo)).perform(scrollTo(), click());

        onView(withId(R.id.home_greeting)).check(matches(withText("Hi, Demo User!")));
        assertEquals(UserStore.DEMO_USERNAME, store().getCurrentUser().getUsername());
    }

    @Test
    public void typedCredentialsSignIn() {
        ActivityScenario.launch(LoginActivity.class);
        type(R.id.input_username, "  DEMO "); // usernames ignore case and spaces
        onView(withId(R.id.input_password)).perform(scrollTo(), typeText(UserStore.DEMO_PASSWORD), closeSoftKeyboard());
        onView(withId(R.id.btn_login)).perform(scrollTo(), click());

        onView(withId(R.id.home_summary)).check(matches(isDisplayed()));
    }

    @Test
    public void alreadySignedInSkipsLoginScreen() {
        TestSupport.signInDemoUser();
        ActivityScenario.launch(LoginActivity.class);
        onView(withId(R.id.home_greeting)).check(matches(isDisplayed()));
    }

    @Test
    public void homeScreenSendsSignedOutUsersToLogin() {
        ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.btn_login)).check(matches(isDisplayed()));
    }

    @Test
    public void signUpCreatesAccountAndSignsIn() {
        ActivityScenario.launch(LoginActivity.class);
        onView(withId(R.id.btn_go_register)).perform(scrollTo(), click());

        type(R.id.input_display_name, "Ethan");
        type(R.id.input_username, "ethan_l");
        type(R.id.input_email, "ethan@example.com");
        type(R.id.input_password, "secret123");
        type(R.id.input_confirm, "secret123");
        onView(withId(R.id.btn_register)).perform(scrollTo(), click());

        onView(withId(R.id.home_greeting)).check(matches(withText("Hi, Ethan!")));
        User user = store().getCurrentUser();
        assertNotNull(user);
        assertEquals("ethan_l", user.getUsername());
        assertEquals("ethan@example.com", user.getEmail());
    }

    @Test
    public void signUpValidatesEveryField() {
        ActivityScenario.launch(LoginActivity.class);
        onView(withId(R.id.btn_go_register)).perform(scrollTo(), click());

        type(R.id.input_username, "ab");          // too short
        type(R.id.input_email, "not-an-email");
        type(R.id.input_password, "123");         // too short
        type(R.id.input_confirm, "456");          // different
        onView(withId(R.id.btn_register)).perform(scrollTo(), click());

        onView(withText(context().getString(R.string.auth_error_username_length, 3, 20)))
                .check(matches(shown()));
        onView(withText(R.string.auth_error_email)).check(matches(shown()));
        onView(withText(context().getString(R.string.auth_error_password_short, 6)))
                .check(matches(shown()));
        onView(withText(R.string.auth_error_passwords_different)).check(matches(shown()));
        assertFalse(store().isLoggedIn());
    }

    @Test
    public void signUpRejectsTakenUsername() {
        ActivityScenario.launch(LoginActivity.class);
        onView(withId(R.id.btn_go_register)).perform(scrollTo(), click());

        type(R.id.input_username, "Demo");
        type(R.id.input_password, "another1");
        type(R.id.input_confirm, "another1");
        onView(withId(R.id.btn_register)).perform(scrollTo(), click());

        onView(withText(R.string.register_error_taken)).check(matches(shown()));
    }

    @Test
    public void editingProfileUpdatesGreeting() {
        TestSupport.signInDemoUser();
        ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.btn_account)).perform(scrollTo(), click());

        type(R.id.input_display_name, "Chef Max");
        onView(withId(R.id.btn_save_profile)).perform(scrollTo(), click());
        pressBack();

        onView(withId(R.id.home_greeting)).check(matches(withText("Hi, Chef Max!")));
        assertEquals("Chef Max", store().getCurrentUser().getDisplayName());
    }

    @Test
    public void signOutReturnsToLogin() {
        TestSupport.signInDemoUser();
        ActivityScenario.launch(MainActivity.class);
        onView(withId(R.id.btn_account)).perform(scrollTo(), click());
        onView(withId(R.id.btn_logout)).perform(scrollTo(), click());

        onView(withId(R.id.btn_login)).check(matches(isDisplayed()));
        assertNull(store().getCurrentUser());
    }

    @Test
    public void loginScreenSurvivesRotation() {
        ActivityScenario<LoginActivity> scenario = ActivityScenario.launch(LoginActivity.class);
        type(R.id.input_username, "demo");
        scenario.recreate();
        onView(withId(R.id.input_username)).check(matches(withText("demo"))); // text is kept
    }
}
