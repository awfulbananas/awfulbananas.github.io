package main;

import java.io.*;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

import HTML.*;
import com.sun.source.tree.Tree;

/**
 * @author awfulbananas
 * This is a script to generate parts of my website based on the files already in the site folder.
 * Yes, I could have used any number of static site generators already out there, but doing things
 * from scratch is fun.
 */

public class Main {
    public static boolean DEBUG_OUT;
    public static boolean LOCAL_BUILD;

    /**
     *
     * @param args a list of arguments for the site generator,
     *             args[0] is a boolean for whether to print debug output,
     *             args[1] is a boolean for whether to build the site for github or for my computer.
     *             (yes there are differences, yes it's annoying)
     * @throws IOException throws an IOException when one of the file reading methods has an IOException,
     *                     if this ever happens to code on the repo, something's gone terribly wrong, since this only
     *                     accesses files local to the repo
     */
    static void main(String[] args) throws IOException {
        if(args.length > 1) {
            LOCAL_BUILD = Boolean.parseBoolean(args[1]);
        } else {
            LOCAL_BUILD = true;
        }
        if(args.length > 0) {
            DEBUG_OUT = Boolean.parseBoolean(args[0]);
        } else {
            DEBUG_OUT = true;
        }

        if(DEBUG_OUT) {
            System.out.println("Local Build: " + LOCAL_BUILD);
        }

        Path projectRoot = findProjectRoot();
        Path siteFolder = projectRoot.resolve("site");
        Path siteOutputFolder = projectRoot.resolve("siteBuild");
        //if there's already a build output, replace it
        if(Files.exists(siteOutputFolder)) {
            delDirRecursive(siteOutputFolder.toFile());
        }
        Files.createDirectory(siteOutputFolder);
        if(DEBUG_OUT) System.out.println("loading css files");
        copyFolderShallow(siteFolder, siteOutputFolder, "css");

        if(DEBUG_OUT) System.out.println("copying resources");
        copyFolderShallow(siteFolder, siteOutputFolder, "resources");

        if(DEBUG_OUT) System.out.println("loading template file");
        File templateFile = siteFolder.resolve("template.html").toFile();
        HTMLDocument template = HTMLDocument.parseHTML(new FileInputStream(templateFile));
        template.getRoot().purgeWhitespaceText();

        if(DEBUG_OUT) System.out.println("creating home index file");
        HTMLDocument home = template.copy();
        buildHomePage(home, siteFolder);

        if(DEBUG_OUT) System.out.println("creating about index file");
        HTMLDocument about = template.copy();
        buildAboutPage(about);

        if(DEBUG_OUT) System.out.println("creating blog index file");
        HTMLDocument blogIndex = template.copy();
        buildBlogIndex(blogIndex, siteFolder);

        if(DEBUG_OUT) System.out.println("creating portfolio index file");
        HTMLDocument portfolioIndex = template.copy();
        buildPortfolioIndex(portfolioIndex);

        home.print(new PrintStream(siteOutputFolder.resolve("index.html").toFile()));
        writePageIndex(siteOutputFolder, "about", about);
        writePageIndex(siteOutputFolder, "blog", blogIndex);
        writePageIndex(siteOutputFolder, "portfolio", portfolioIndex);

    }

    public static void resolveGlobalPagePathsToRelative(HTMLDocument page, String pageFolder) {
        recursiveResolvePaths(page.getRoot(), pageFolder);
    }

    public static void recursiveResolvePaths(HTMLNode html, String pageFolder) {
        HTMLElement elem = html.asElement();
        if(elem == null) return;
        resolvePathInAttribute(elem, pageFolder, "href");
        resolvePathInAttribute(elem, pageFolder, "src");


        for(HTMLNode child : elem.getChildren()) {
            recursiveResolvePaths(child, pageFolder);
        }
    }

    public static void resolvePathInAttribute(HTMLElement elem, String pageFolder, String attr) {
        if(!elem.hasAttribute(attr)) return;
        String href = elem.getAttribute(attr);
        if(!href.startsWith("http")) {
            String[] pagePaths = pageFolder.split("/");
            String[] hrefPaths = href.split("/");
            if(pageFolder.isEmpty()) {
                pagePaths = new String[0];
            }
            int sharedPathCount = 0;
            for(; sharedPathCount < Math.min(pagePaths.length, hrefPaths.length); sharedPathCount++) {
                if(!pagePaths[sharedPathCount].equals(hrefPaths[sharedPathCount])) {
                    break;
                }
            }
            StringBuilder newHref = new StringBuilder();
            for(int i = sharedPathCount; i < pagePaths.length; i++) {
                newHref.append("../");
            }
            for(int i = sharedPathCount; i < hrefPaths.length; i++) {
                newHref.append(hrefPaths[i]).append("/");
            }
            newHref.deleteCharAt(newHref.length() - 1);
            if(!LOCAL_BUILD && newHref.lastIndexOf("index.html") >= 0) {
                newHref.delete(newHref.length() - 10, newHref.length());
                if(newHref.isEmpty()) {
                    newHref.append("./");
                }
            }
            elem.setAttribute(attr, newHref.toString());
        }
    }

    public static void writePageIndex(Path siteOutputFolder, String pageName, HTMLDocument page) throws FileNotFoundException {
        Path pageLoc = siteOutputFolder.resolve(pageName);
        pageLoc.toFile().mkdir();
        page.print(new PrintStream(pageLoc.resolve("index.html").toFile()));
    }

    public static void buildHomePage(HTMLDocument page, Path siteFolder) throws IOException {
        page.getHead().getChildElementByTag("title").add(new HTMLText("Awfulbananas' Site | Home"));
        HTMLElement para = page.getBody().getChildElementByTag("main").add(new HTMLElement("p")).asElement();
        Scanner in = new Scanner(siteFolder.resolve("homePageContent.txt"));
        while(in.hasNextLine()) {
            para.add(new HTMLText(in.nextLine()));
            para.add(new HTMLElement("br"));
        }
        resolveGlobalPagePathsToRelative(page, "");
    }

    public static void buildAboutPage(HTMLDocument page) {
        page.getHead().getChildElementByTag("title").add(new HTMLText("Awfulbananas' Site | About"));
        page.getBody().getChildElementByTag("main").add(new HTMLElement("p", new HTMLText("About page under construction, check back later!")));
        resolveGlobalPagePathsToRelative(page, "about");
    }

    public static void buildBlogIndex(HTMLDocument page, Path siteFolder) throws IOException {
        page.getHead().getChildElementByTag("title").add(new HTMLText("Awfulbananas' Site | Blog"));
        HTMLElement para = page.getBody().getChildElementByTag("main").add(new HTMLElement("p")).asElement();
        Scanner in = new Scanner(siteFolder.resolve("tempBlogPageContent.txt"));
        while(in.hasNextLine()) {
            para.add(new HTMLText(in.nextLine()));
            para.add(new HTMLElement("br"));
        }
        resolveGlobalPagePathsToRelative(page, "blog");
    }

    public static void buildPortfolioIndex(HTMLDocument page) {
        page.getHead().getChildElementByTag("title").add(new HTMLText("Awfulbananas' Site | Portfolio"));
        page.getBody().getChildElementByTag("main").add(new HTMLElement("p", new HTMLText("Portfolio page under construction, check back later!")));
        resolveGlobalPagePathsToRelative(page, "portfolio");
    }

    public static void copyFolderShallow(Path siteFolder, Path buildFolder, String folderName) throws IOException {
        Path cssFolder = siteFolder.resolve(folderName);
        Path cssBuildFolder =  buildFolder.resolve(folderName);
        Files.createDirectory(cssBuildFolder);

        Iterator<Path> cssFileItr = Files.list(cssFolder).iterator();
        while(cssFileItr.hasNext()) {
            Path p = cssFileItr.next();
            Files.copy(p, cssBuildFolder.resolve(p.getFileName()));
        }
    }

    public static Path findProjectRoot() throws IOException {
        LinkedList<Path> toCheck = new LinkedList<>();
        Set<Path> covered = new HashSet<>();
        toCheck.add(FileSystems.getDefault().getPath("."));
        covered.add(toCheck.peek());
        while(!toCheck.isEmpty()) {
            Path curLoc = toCheck.remove();
            if(!Files.exists(curLoc) || !Files.isDirectory(curLoc)) {
                //if(DEBUG_OUT) System.out.println("didn't exist: " + curLoc);
                continue;
            }
            if(DEBUG_OUT) System.out.println("currently checking: " + curLoc);
            Path parent = curLoc.resolve("..").normalize();
            if(!covered.contains(parent)) {
                if(parent.getFileName().toString().equals("website") || parent.getFileName().toString().equals("awfulbananas.github.io")) {
                    return parent;
                }
                toCheck.addFirst(parent);
                covered.add(parent);
            }
            Stream<Path> childrenStream = Files.list(curLoc);
            Iterator<Path> children = childrenStream.iterator();
            for (Iterator<Path> it = children; it.hasNext(); ) {
                Path f = it.next();
                if(f.getFileName().toString().equals("website") || f.getFileName().toString().equals("awfulbananas.github.io")) {
                    return f;
                }
                if(!covered.contains(f)) {
                    toCheck.addFirst(f);
                    covered.add(f);
                }
            }
        }
        throw new RuntimeException("failed to find website folder");
    }

    public static void copyToBuild(Path siteFolder, Path buildFolder, String fileName) throws IOException {
        Files.copy(siteFolder.resolve(fileName), buildFolder.resolve(fileName));
    }

    public static void delDirRecursive(File dir) {
        for(File f : dir.listFiles()) {
            if(f.isDirectory()) {
                delDirRecursive(f);
            } else {
                f.delete();
            }
        }
        dir.delete();
    }

}
