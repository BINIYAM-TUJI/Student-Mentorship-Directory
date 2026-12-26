import java.awt.Component;
import java.awt.Dimension;
import java.nio.file.Path;
import java.util.ArrayList;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

/**
 * Optional graphical front end built with Swing — the "GUI" beyond-class construct the
 * final presentation sheet awards extra points for. It reuses exactly the same managers
 * (DirectoryManager, RequestManager, SessionManager, MatchEngine) and the same data file
 * as the console Main, so both front ends share one model. The console app stays the
 * main demo path; this window is the "we also investigated GUIs" demonstration.
 * Run with: java -cp out GuiLauncher   (needs a display, not headless)
 * (Owner: Member 5)
 */
public class GuiLauncher {
    private static final String DATA_FILE = "directory_data.txt";
    private static final DirectoryManager dir = new DirectoryManager();
    private static RequestManager requests;
    private static SessionManager sessions;
    private static MatchEngine engine;

    private static JFrame frame;
    private static DefaultTableModel model;
    private static JTextArea log;

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // default look and feel is fine
        }
        // managers first, then data: loadData() rebuilds the waiting lists and runs expiry
        requests = new RequestManager(dir);
        sessions = new SessionManager(dir);
        engine = new MatchEngine(dir);
        loadData();
        SwingUtilities.invokeLater(GuiLauncher::buildUi);
    }

    private static void loadData() {
        try {
            if (!FileHandler.load(dir, DATA_FILE)) {
                SeedData.load(dir);
                note("(First run: demo data loaded. Students S001-S004, mentors M001-M003,"
                        + " admin A001 with password \"admin123\".)");
            }
        } catch (FileHandler.PersistenceException e) {
            dir.clearAll();
            SeedData.load(dir);
            note("Could not read the data file, demo data loaded instead.");
        }
        // the RequestManager was built before the data was loaded, so the saved
        // waiting lists must be rebuilt now - otherwise waiting students never move up
        requests.rebuildWaitlists();
        requests.expireOldRequests();
    }

    // ---------- UI construction ----------
    private static void buildUi() {
        frame = new JFrame("SIT Student Skills & Mentorship Directory (GUI)");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setSize(1000, 640);
        frame.setLocationRelativeTo(null);

        String[] columns = {"ID", "Role", "Name", "Email", "Details"};
        model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        JTable table = new JTable(model);
        table.setRowHeight(22);
        refreshTable();

        log = new JTextArea();
        log.setEditable(false);
        log.setLineWrap(true);
        log.setWrapStyleWord(true);
        JScrollPane logScroll = new JScrollPane(log);
        logScroll.setPreferredSize(new Dimension(960, 170));

        JPanel buttons = new JPanel();
        buttons.setLayout(new BoxLayout(buttons, BoxLayout.Y_AXIS));
        buttons.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        buttons.add(button("Refresh table", GuiLauncher::refreshTable));
        buttons.add(spacer());
        buttons.add(button("Register student", GuiLauncher::registerStudent));
        buttons.add(button("Register mentor", GuiLauncher::registerMentor));
        buttons.add(button("Add / update skill", GuiLauncher::addSkill));
        buttons.add(spacer());
        buttons.add(button("Search by skill", GuiLauncher::searchSkill));
        buttons.add(button("Find my best mentors", GuiLauncher::findMentors));
        buttons.add(button("Learning roadmap", GuiLauncher::roadmap));
        buttons.add(spacer());
        buttons.add(button("Send mentorship request", GuiLauncher::sendRequest));
        buttons.add(button("Mentor inbox (answer)", GuiLauncher::mentorInbox));
        buttons.add(button("Close a mentorship", GuiLauncher::closeMentorship));
        buttons.add(spacer());
        buttons.add(button("Log session + rate", GuiLauncher::logSession));
        buttons.add(button("My session history", GuiLauncher::mentorHistory));
        buttons.add(button("Endorse a skill", GuiLauncher::endorse));
        buttons.add(button("Promotion check", GuiLauncher::promotion));
        buttons.add(spacer());
        buttons.add(button("Admin reports (login)", GuiLauncher::adminReports));
        buttons.add(button("Save now", GuiLauncher::saveNow));
        buttons.add(button("Save & exit", () -> { saveNow(); System.exit(0); }));

        frame.add(buttons, java.awt.BorderLayout.WEST);
        frame.add(new JScrollPane(table), java.awt.BorderLayout.CENTER);
        frame.add(logScroll, java.awt.BorderLayout.SOUTH);
        frame.setVisible(true);
        note("Loaded " + dir.getAllPeople().size() + " people. Today: " + dir.getToday());
    }

    private static JButton button(String text, Runnable action) {
        JButton b = new JButton(text);
        b.setAlignmentX(Component.CENTER_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        b.addActionListener(e -> {
            try {
                action.run();
            } catch (DialogCancelledException c) {
                note("Cancelled.");
            } catch (Exception ex) {
                error("Problem: " + ex.getMessage());
            }
        });
        return b;
    }

    private static Component spacer() {
        return Box.createVerticalStrut(8);
    }

    // ---------- dialog helpers ----------
    private static String ask(String message) {
        String v = JOptionPane.showInputDialog(frame, message);
        return v == null ? "" : v.trim();
    }

    private static int askInt(String message, int min, int max) {
        while (true) {
            // asked directly (not via ask()) so Cancel can be told apart from a blank answer
            String v = JOptionPane.showInputDialog(frame, message + " (" + min + "-" + max + "):");
            if (v == null) {   // Cancel or closed box: abort the action, never loop
                throw new DialogCancelledException();
            }
            try {
                int n = Integer.parseInt(v.trim());
                if (n >= min && n <= max) return n;
            } catch (NumberFormatException e) { /* try again */ }
            error("Please enter a number from " + min + " to " + max + ".");
        }
    }

    /** Cancel on a number dialog aborts the whole action instead of looping forever. */
    private static class DialogCancelledException extends RuntimeException { }

    private static void say(String message) {
        JOptionPane.showMessageDialog(frame, message);
    }

    private static void error(String message) {
        JOptionPane.showMessageDialog(frame, message, "Problem", JOptionPane.ERROR_MESSAGE);
    }

    private static void note(String text) {
        if (log == null) {          // called before the window exists: fall back to the console
            System.out.println(text);
            return;
        }
        log.append(text + "\n");
        log.setCaretPosition(log.getDocument().getLength());
    }

    private static Student askStudent() {
        Person p = dir.find(ask("Your student ID:"));
        if (p instanceof Student) return (Student) p;
        error("No student with that ID.");
        return null;
    }

    private static Mentor askMentor() {
        Person p = dir.find(ask("Your mentor ID:"));
        if (p instanceof Mentor) return (Mentor) p;
        error("No mentor with that ID.");
        return null;
    }

    // ---------- actions (same logic as the console menu) ----------
    private static void refreshTable() {
        requests.expireOldRequests();
        model.setRowCount(0);
        for (Person p : dir.getAllPeople()) {
            String details;
            if (p instanceof Mentor) {
                Mentor m = (Mentor) p;
                details = "badge: " + m.getBadge() + " | capacity " + m.getActiveMentees() + "/" + m.getMaxMentees()
                        + " | avg " + String.format("%.1f", m.getAverageRating());
            } else if (p instanceof Student) {
                Student s = (Student) p;
                details = "exp " + s.getExperience() + "/5 | goal: "
                        + (s.getGoalSkill().isEmpty() ? "-" : s.getGoalSkill())
                        + " | sessions " + s.getCompletedSessions();
            } else {
                details = "lab staff (admin area)";
            }
            model.addRow(new String[]{p.getId(), p.getRole(), p.getName(), p.getEmail(), details});
        }
    }

    private static void registerStudent() {
        Student s = new Student(ask("New ID (e.g. S010):"), ask("Full name:"),
                ask("Email (e.g. name@sit.edu):"), askInt("Experience level", 1, 5));
        s.setGoalSkill(ask("Learning goal skill (e.g. Java OOP):"));
        String err = dir.addPerson(s);
        if (err == null) {
            say("Welcome, " + s.getName() + "!");
            refreshTable();
        } else {
            error("Could not register: " + err);
        }
    }

    private static void registerMentor() {
        Mentor m = new Mentor(ask("New ID (e.g. M010):"), ask("Full name:"),
                ask("Email (e.g. name@sit.edu):"), ask("Availability (e.g. Weekends):"),
                askInt("Max mentees at once", 1, 10));
        String err = dir.addPerson(m);
        if (err == null) {
            say("Mentor registered. Use 'Add / update skill' to list expertise.");
            refreshTable();
        } else {
            error("Could not register: " + err);
        }
    }

    private static void addSkill() {
        Person p = dir.find(ask("Your ID:"));
        if (p == null) { error("ID not found."); return; }
        String skill = ask("Skill name:");
        if (skill.isEmpty()) return;
        p.addOrUpdateSkill(skill, askInt("Level", 1, 5));
        say("Saved. Skills: " + p.skillsToText());
        refreshTable();
    }

    private static void searchSkill() {
        ArrayList<Person> found = dir.searchBySkill(ask("Skill or topic to search:"));
        if (found.isEmpty()) { say("Nobody lists that skill yet."); return; }
        StringBuilder sb = new StringBuilder(found.size() + " person(s) found:\n\n");
        for (Person p : found) sb.append(p.describe()).append("\n\n");
        note(sb.toString());
    }

    private static void findMentors() {
        Student s = askStudent();
        if (s == null) return;
        if (s.getGoalSkill().isEmpty()) s.setGoalSkill(ask("You have no goal yet. Goal skill:"));
        ArrayList<Mentor> ranked = engine.rankMentors(s);
        note("Matching style: " + engine.getMatcher().getLabel() + " | Goal: " + s.getGoalSkill());
        if (ranked.isEmpty()) { note("No mentor has this skill yet. The admins will see your demand!"); return; }
        int rank = 1;
        StringBuilder sb = new StringBuilder();
        for (Mentor m : ranked) {
            sb.append(String.format("%d. %s (%s) - MATCH %.1f%%  [%s]%n   %s%n", rank++, m.getName(), m.getId(),
                    engine.getMatcher().score(s, m), m.getBadge(), engine.getMatcher().explain(s, m)));
        }
        note(sb.toString());
    }

    private static void roadmap() {
        Student s = askStudent();
        if (s == null) return;
        if (s.getGoalSkill().isEmpty()) { error("Set a goal via 'Add / update skill' first."); return; }
        StringBuilder sb = new StringBuilder("Roadmap to: " + s.getGoalSkill() + "\n");
        for (String line : engine.buildRoadmap(s)) sb.append("  ").append(line).append('\n');
        note(sb.toString());
    }

    private static void sendRequest() {
        Student s = askStudent();
        if (s == null) return;
        String mentorId = ask("Mentor ID:");
        String topic = ask("Topic (blank = your goal \"" + s.getGoalSkill() + "\"):");
        if (topic.isEmpty()) topic = s.getGoalSkill();
        String result = requests.sendRequest(s.getId(), mentorId, topic);
        say(result);
        refreshTable();
    }

    private static void mentorInbox() {
        Mentor m = askMentor();
        if (m == null) return;
        StringBuilder sb = new StringBuilder();
        for (MentorshipRequest r : requests.forMentor(m.getId())) sb.append(r).append('\n');
        if (sb.length() == 0) { say("Inbox empty."); return; }
        note("Inbox of " + m.getName() + ":\n" + sb);
        String id = ask("Request number to answer (blank to skip):");
        if (id.isEmpty()) return;
        boolean accept = ask("Accept? (y/n):").equalsIgnoreCase("y");
        say(requests.respond(m.getId(), Integer.parseInt(id), accept));
        refreshTable();
    }

    private static void closeMentorship() {
        String result = requests.closeMentorship(Integer.parseInt(ask("Request number:")));
        say(result);
        refreshTable();
    }

    private static void logSession() {
        int id = Integer.parseInt(ask("Request number of the mentorship:"));
        String topic = ask("Session topic:");
        int rating = askInt("Rating for the mentor", 1, 5);
        say(sessions.logSession(id, topic, rating));
        refreshTable();
    }

    private static void mentorHistory() {
        Mentor m = askMentor();
        if (m == null) return;
        note(sessions.historyText(m.getId()));
    }

    private static void endorse() {
        String from = ask("Your ID:");
        String to = ask("ID of the person you endorse:");
        String skill = ask("Skill name:");
        say(sessions.endorse(from, to, skill));
        refreshTable();
    }

    private static void promotion() {
        Student s = askStudent();
        if (s == null) return;
        String status = sessions.promotionStatus(s);
        int go = JOptionPane.showConfirmDialog(frame, status + "\n\nTry to become a mentor now?",
                "Promotion check", JOptionPane.YES_NO_OPTION);
        if (go == JOptionPane.YES_OPTION) say(sessions.promote(s.getId()));
        refreshTable();
    }

    private static void adminReports() {
        String id = ask("Admin ID (demo: A001):");
        if (!(dir.find(id) instanceof Administrator)) {
            error("No administrator with that ID. Reports are for admins only.");
            return;
        }
        Administrator admin = (Administrator) dir.find(id);
        if (!admin.checkPassword(ask("Password:"))) {
            error("Wrong password. Access denied.");
            return;
        }
        note("Admin " + admin.getName() + " opened the reports.\n\n" + ReportGenerator.allReports(dir, requests));
        int go = JOptionPane.showConfirmDialog(frame, "Export all reports to a text file?",
                "Export", JOptionPane.YES_NO_OPTION);
        if (go == JOptionPane.YES_OPTION) {
            try {
                Path out = ReportGenerator.exportToFile(dir, requests, "sit_reports");
                say("Exported to " + out.toAbsolutePath());
            } catch (Exception e) {
                error("Export failed: " + e.getMessage());
            }
        }
    }

    private static void saveNow() {
        try {
            FileHandler.save(dir, DATA_FILE);
            note("Data saved to " + DATA_FILE + ".");
        } catch (FileHandler.PersistenceException e) {
            error("Could not save: " + e.getMessage());
        }
    }
}
