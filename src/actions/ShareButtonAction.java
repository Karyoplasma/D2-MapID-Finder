package actions;

import java.awt.Toolkit;
import java.awt.datatransfer.StringSelection;
import java.awt.event.ActionEvent;
import javax.swing.AbstractAction;
import javax.swing.Action;
import javax.swing.JOptionPane;
import gui.MapIDGUI;

public class ShareButtonAction extends AbstractAction {
	private static final long serialVersionUID = -3935112301831852842L;

	private static final String NEWLINE = System.getProperty("line.separator");

	private MapIDGUI gui;

	public ShareButtonAction(MapIDGUI gui) {
		putValue(Action.NAME, "Share");
		this.gui = gui;
	}

	@Override
	public void actionPerformed(ActionEvent e) {
		String seed = this.gui.getSeed();
		if (seed.isEmpty()) {
			return;
		} else {
			StringBuilder buffer = new StringBuilder("Shared by: ");

			buffer.append(this.gui.getCharInfo());
			buffer.append(NEWLINE);
			buffer.append(NEWLINE);
			buffer.append("-seed ");
			buffer.append(seed);
			String notes = this.gui.getNotes();
			if (!notes.isEmpty()) {
				buffer.append(NEWLINE);
				buffer.append(NEWLINE);
				buffer.append("Notes: ").append(notes);
			}
			StringSelection shareData = new StringSelection(buffer.toString());
			Toolkit.getDefaultToolkit().getSystemClipboard().setContents(shareData, null);
			JOptionPane.showMessageDialog(this.gui.getFrame(), "Copied to clipboard!", "Information",
					JOptionPane.INFORMATION_MESSAGE);
		}
	}
}
