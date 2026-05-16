package com.pdftools.app.activities.Scanner;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ScannerSession {
    private static volatile ScannerSession instance;

    private final List<ScannedPage> pages = new ArrayList<>();

    private ScannerSession() {
    }

    public static ScannerSession getInstance() {
        if (instance == null) {
            synchronized (ScannerSession.class) {
                if (instance == null) {
                    instance = new ScannerSession();
                }
            }
        }
        return instance;
    }

    public synchronized void addPage(ScannedPage page) {
        if (page != null) {
            pages.add(page);
        }
    }

    public synchronized void removePage(String id) {
        if (id == null) return;
        pages.removeIf(page -> id.equals(page.getId()));
    }

    public synchronized void updatePage(ScannedPage updatedPage) {
        if (updatedPage == null || updatedPage.getId() == null) return;
        for (int i = 0; i < pages.size(); i++) {
            if (updatedPage.getId().equals(pages.get(i).getId())) {
                pages.set(i, updatedPage);
                return;
            }
        }
    }

    public synchronized void movePage(int from, int to) {
        if (from < 0 || to < 0 || from >= pages.size() || to >= pages.size() || from == to) {
            return;
        }
        ScannedPage page = pages.remove(from);
        pages.add(to, page);
    }

    public synchronized void clear() {
        pages.clear();
    }

    public synchronized List<ScannedPage> getPages() {
        return Collections.unmodifiableList(new ArrayList<>(pages));
    }

    public synchronized ScannedPage getPage(String id) {
        if (id == null) return null;
        for (ScannedPage page : pages) {
            if (id.equals(page.getId())) {
                return page;
            }
        }
        return null;
    }

    public synchronized boolean hasPages() {
        return !pages.isEmpty();
    }

    public synchronized int size() {
        return pages.size();
    }
}
