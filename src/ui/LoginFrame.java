package ui;

import model.Role;
import model.User;
import service.AuthService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Optional;
import java.util.function.Consumer;

/** Login window. Uses the same colours and buttons as the rest of the app. */
public class LoginFrame extends JFrame {
    private final AuthService authService;
    private final Consumer<User> onLoginSuccess;   // what to do after a correct login

    private final JTextField usernameField = Ui.field("Username");
    private final JPasswordField passwordField = new JPasswordField();
    private final JLabel errorLabel = Ui.label(" ", 12.5f, false, Theme.DANGER);

    public LoginFrame(AuthService authService, Consumer<User> onLoginSuccess) {
        super("Online Assignment Submission System - Login");
        this.authService = authService;
        this.onLoginSuccess = onLoginSuccess;

        // grey page background with a white card in the middle
        JPanel page = new JPanel(new GridBagLayout());
        page.setBackground(Theme.PAGE);
        page.add(buildCard());
        setContentPane(page);

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(520, 480);
        setMinimumSize(new Dimension(440, 440));
        setLocationRelativeTo(null);
    }

    private JPanel buildCard() {
        Ui.RoundPanel card = new Ui.RoundPanel(null, Color.WHITE, Theme.BORDER, 18, 1f);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(30, 34, 30, 34));
        card.setPreferredSize(new Dimension(380, 385));

        card.add(Ui.label("Sign in", 25, true, Theme.TITLE));
        card.add(Box.createVerticalStrut(6));
        card.add(Ui.label("SDA \u00B7 BCS-3B \u00B7 Online Assignment Submission", 12, false, Theme.MUTED));
        card.add(Box.createVerticalStrut(10));

        card.add(Ui.caption("Username"));
        Ui.stretch(usernameField);
        card.add(usernameField);

        card.add(Ui.caption("Password"));
        passwordField.setFont(Theme.font(Font.PLAIN, 13.5f));
        passwordField.setForeground(Theme.TEXT);
        passwordField.setBorder(new Ui.RoundBorder(Theme.BORDER, 12));
        Ui.stretch(passwordField);
        card.add(passwordField);

        card.add(Box.createVerticalStrut(8));
        card.add(errorLabel);
        card.add(Box.createVerticalStrut(8));

        Ui.Pill loginButton = new Ui.Pill("Login", Ui.Kind.PRIMARY);
        loginButton.addActionListener(e -> doLogin());
        Ui.stretch(loginButton);
        card.add(loginButton);
        getRootPane().setDefaultButton(loginButton);   // pressing Enter clicks Login

        card.add(Box.createVerticalStrut(8));
        Ui.Pill create = new Ui.Pill("Create account", Ui.Kind.GHOST);
        create.addActionListener(e -> showCreateAccount());
        Ui.stretch(create);
        card.add(create);

        return card;
    }

    /** Pop-up with the sign-up form. On success the new username is filled into the login box. */
    private void showCreateAccount() {
        JTextField name = Ui.field("Full name");
        JTextField user = Ui.field("Username");
        JPasswordField pass = new JPasswordField(), again = new JPasswordField();
        JComboBox<Role> role = new JComboBox<>(Role.values());
        JPasswordField code = new JPasswordField();
        code.setEnabled(false);
        role.addActionListener(e -> code.setEnabled(role.getSelectedItem() == Role.TEACHER));

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 4));
        form.add(new JLabel("Full name")); form.add(name);
        form.add(new JLabel("Username")); form.add(user);
        form.add(new JLabel("Password (6+ characters)")); form.add(pass);
        form.add(new JLabel("Repeat password")); form.add(again);
        form.add(new JLabel("I am a")); form.add(role);
        form.add(new JLabel("Teacher code (teachers only)")); form.add(code);
        role.setSelectedItem(Role.STUDENT);

        while (JOptionPane.showConfirmDialog(this, form, "Create account", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            try {
                authService.register(name.getText(), user.getText(), new String(pass.getPassword()),
                        new String(again.getPassword()), (Role) role.getSelectedItem(), new String(code.getPassword()));
                usernameField.setText(user.getText().trim());
                passwordField.setText("");
                errorLabel.setText(" ");
                JOptionPane.showMessageDialog(this, "Account created. You can now sign in.");
                return;
            } catch (service.ValidationException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot create account", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void doLogin() {
        String username = usernameField.getText();
        String password = new String(passwordField.getPassword());

        if (username.isBlank() || password.isEmpty()) {
            errorLabel.setText("Please enter your username and password.");
            return;
        }
        Optional<User> user = authService.login(username, password);
        if (user.isPresent()) {
            dispose();                          // close the login window
            onLoginSuccess.accept(user.get());  // open the main window
        } else {
            errorLabel.setText("Wrong username or password.");
            passwordField.setText("");
            passwordField.requestFocusInWindow();
        }
    }
}
