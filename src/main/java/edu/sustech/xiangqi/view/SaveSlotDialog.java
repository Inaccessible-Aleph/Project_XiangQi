package edu.sustech.xiangqi.view;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

// 存档管理对话框：列出当前用户自己的存档槽，支持保存 / 读取 / 删除
public final class SaveSlotDialog extends JDialog {
    private static final long serialVersionUID = 1L;

    /** 存档操作回调，由控制器实现，视图不直接依赖存档逻辑。 */
    public interface Actions {
        List<Slot> listSlots() throws Exception;

        void save(String slot) throws Exception;

        void load(String slot) throws Exception;

        void delete(String slot) throws Exception;
    }

    /** 一个槽位的显示信息。 */
    public record Slot(String name, String detail) {
        @Override
        public String toString() {
            return detail == null || detail.isBlank() ? name : name + "      " + detail;
        }
    }

    private final Actions actions;
    private final DefaultListModel<Slot> model = new DefaultListModel<>();
    private final JList<Slot> slotList = new JList<>(model);
    private final JTextField slotField = new JTextField(12);

    public SaveSlotDialog(Window owner, Actions actions) {
        super(owner, "存档管理", ModalityType.APPLICATION_MODAL);
        this.actions = actions;
        buildUi();
        refresh();
    }

    private void buildUi() {
        setLayout(new BorderLayout(8, 8));

        JPanel center = new JPanel(new BorderLayout(6, 6));
        center.setBorder(BorderFactory.createEmptyBorder(10, 10, 0, 10));
        slotList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        slotList.setVisibleRowCount(8);
        center.add(new JScrollPane(slotList), BorderLayout.CENTER);
        center.add(new JLabel("提示：双击槽位可以直接读取。"), BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 6));
        bottom.add(new JLabel("槽位名:"));
        bottom.add(slotField);
        bottom.add(button("保存", e -> onSave()));
        bottom.add(button("读取", e -> onLoad()));
        bottom.add(button("删除", e -> onDelete()));
        bottom.add(button("关闭", e -> dispose()));
        add(bottom, BorderLayout.SOUTH);

        slotList.addListSelectionListener(e -> {
            Slot selected = slotList.getSelectedValue();
            if (!e.getValueIsAdjusting() && selected != null) {
                slotField.setText(selected.name());
            }
        });
        slotList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    onLoad();
                }
            }
        });

        setSize(540, 340);
        setLocationRelativeTo(getOwner());
    }

    private void refresh() {
        model.clear();
        try {
            for (Slot slot : actions.listSlots()) {
                model.addElement(slot);
            }
        } catch (Exception ignored) {
            // 列表读取失败时保持空列表，具体错误在保存 / 读取时提示
        }
    }

    private void onSave() {
        String slot = slotField.getText().trim();
        if (slot.isEmpty()) {
            warn("请先输入槽位名（字母、数字、下划线或短横线）");
            return;
        }
        try {
            actions.save(slot);
            refresh();
            JOptionPane.showMessageDialog(this, "已保存到槽位“" + slot + "”。");
        } catch (Exception e) {
            warn("保存失败：" + describe(e));
        }
    }

    private void onLoad() {
        Slot selected = slotList.getSelectedValue();
        if (selected == null) {
            warn("请先在列表里选择一个槽位");
            return;
        }
        try {
            actions.load(selected.name());
            dispose();
        } catch (Exception e) {
            warn("读取失败：" + describe(e));
        }
    }

    private void onDelete() {
        Slot selected = slotList.getSelectedValue();
        if (selected == null) {
            warn("请先在列表里选择一个槽位");
            return;
        }
        int choice = JOptionPane.showConfirmDialog(this,
                "确定删除存档“" + selected.name() + "”吗？", "删除存档",
                JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            actions.delete(selected.name());
            refresh();
        } catch (Exception e) {
            warn("删除失败：" + describe(e));
        }
    }

    private JButton button(String text, ActionListener action) {
        JButton button = new JButton(text);
        button.addActionListener(action);
        return button;
    }

    private void warn(String message) {
        JOptionPane.showMessageDialog(this, message, "存档", JOptionPane.WARNING_MESSAGE);
    }

    private static String describe(Exception e) {
        String message = e.getMessage();
        return message == null || message.isBlank() ? e.getClass().getSimpleName() : message;
    }
}
