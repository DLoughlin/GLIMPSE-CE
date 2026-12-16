package ModelInterface.ModelGUI2;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.event.TreeExpansionEvent;
import javax.swing.event.TreeExpansionListener;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;

import ModelInterface.InterfaceMain;

/** Run with -Djava.awt.headless=true after compiling the application sources. */
public final class QueryTreeStartupTest {
	private static final int GROUP_COUNT = 330;

	public static void main(String[] args) throws Exception {
		Path tempDir = Files.createTempDirectory("query-tree-startup-");
		Path tempProperties = tempDir.resolve("model_interface.properties");
		try {
			Field propertiesFile = InterfaceMain.class.getDeclaredField("propertiesFile");
			propertiesFile.setAccessible(true);
			propertiesFile.set(null, tempProperties.toFile());
			Constructor<InterfaceMain> constructor = InterfaceMain.class.getDeclaredConstructor();
			constructor.setAccessible(true);
			Field main = InterfaceMain.class.getDeclaredField("main");
			main.setAccessible(true);
			main.set(null, constructor.newInstance());

			DbViewer viewer = new DbViewer();
			Method schedule = DbViewer.class.getDeclaredMethod("scheduleDeferredStartupQueryTreeExpansion");
			schedule.setAccessible(true);
			testStartup(viewer, schedule, true);
			testStartup(viewer, schedule, false);
			System.out.println("Query tree startup tests passed");
		} finally {
			Files.deleteIfExists(tempProperties);
			Files.deleteIfExists(tempDir);
		}
	}

	private static void testStartup(DbViewer viewer, Method schedule, boolean compressed) throws Exception {
		DefaultMutableTreeNode root = new DefaultMutableTreeNode("root");
		DefaultMutableTreeNode top = new DefaultMutableTreeNode("top");
		root.add(top);
		DefaultMutableTreeNode lastNested = null;
		for (int i = 0; i < GROUP_COUNT; i++) {
			DefaultMutableTreeNode group = new DefaultMutableTreeNode("group-" + i);
			DefaultMutableTreeNode nested = new DefaultMutableTreeNode("nested-" + i);
			nested.add(new DefaultMutableTreeNode("query-" + i));
			group.add(nested);
			top.add(group);
			lastNested = nested;
		}
		final DefaultMutableTreeNode completionNode = compressed ? top : lastNested;
		final CountDownLatch expanded = new CountDownLatch(1);
		final JTree tree = new JTree(root) {
			@Override
			public boolean isDisplayable() {
				return true;
			}
		};
		tree.addTreeExpansionListener(new TreeExpansionListener() {
			public void treeExpanded(TreeExpansionEvent event) {
				if (event.getPath().getLastPathComponent() == completionNode) {
					expanded.countDown();
				}
			}
			public void treeCollapsed(TreeExpansionEvent event) { }
		});
		SwingUtilities.invokeAndWait(() -> {
			try {
				InterfaceMain.compressTree = compressed;
				viewer.queryList = tree;
				schedule.invoke(viewer);
			} catch (Exception e) {
				throw new RuntimeException(e);
			}
		});
		if (!expanded.await(15, TimeUnit.SECONDS)) {
			throw new AssertionError("Startup expansion did not complete (compressed=" + compressed + ")");
		}
		SwingUtilities.invokeAndWait(() -> {
			for (int i = 0; i < GROUP_COUNT; i++) {
				DefaultMutableTreeNode group = (DefaultMutableTreeNode) top.getChildAt(i);
				DefaultMutableTreeNode nested = (DefaultMutableTreeNode) group.getChildAt(0);
				if (tree.isExpanded(new TreePath(group.getPath())) == compressed
						|| tree.isExpanded(new TreePath(nested.getPath())) == compressed) {
					throw new AssertionError("Incorrect expansion at group " + i + " (compressed=" + compressed + ")");
				}
			}
		});
	}
}