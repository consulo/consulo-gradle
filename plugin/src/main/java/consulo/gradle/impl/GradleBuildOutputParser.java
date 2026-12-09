package consulo.gradle.impl;

import consulo.compiler.CompileContext;
import consulo.compiler.CompilerMessageCategory;
import consulo.localize.LocalizeValue;
import consulo.virtualFileSystem.util.VirtualFileUtil;

import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Finds the messages of the compilers in the output of a Gradle build.
 *
 * @author VISTALL
 * @since 2026-12-09
 */
final class GradleBuildOutputParser {
    private static final Pattern JAVAC = Pattern.compile("^\\s*(.+\\.java):(\\d+): (error|warning): (.*)$");

    private final CompileContext myContext;
    private final StringBuilder myLine = new StringBuilder();
    // Gradle prints the output of a failed compiler, and repeats it in the description of the failure
    private final Set<String> myReported = new HashSet<>();
    private int myErrorCount;

    GradleBuildOutputParser(CompileContext context) {
        myContext = context;
    }

    synchronized void accept(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                flush();
            }
            else if (c != '\r') {
                myLine.append(c);
            }
        }
    }

    synchronized void flush() {
        String line = myLine.toString();
        myLine.setLength(0);

        Matcher matcher = JAVAC.matcher(line);
        if (!matcher.matches() || !myReported.add(line.trim())) {
            return;
        }

        boolean error = "error".equals(matcher.group(3));
        if (error) {
            myErrorCount++;
        }
        myContext.newMessage(error ? CompilerMessageCategory.ERROR : CompilerMessageCategory.WARNING, LocalizeValue.of(matcher.group(4)))
            .url(VirtualFileUtil.pathToUrl(matcher.group(1)))
            .position(Integer.parseInt(matcher.group(2)), 1)
            .add();
    }

    synchronized int getErrorCount() {
        return myErrorCount;
    }
}
