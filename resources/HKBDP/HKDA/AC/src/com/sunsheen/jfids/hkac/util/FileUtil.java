package com.sunsheen.jfids.hkac.util;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Stream;

import com.sunsheen.jfids.commons.io.FilenameUtils;
import com.sunsheen.jfids.hkac.entities.FileInfo;

public class FileUtil {
	/**
	 * 封装文件相关信息
	 * @param files
	 * @return
	 */
	public static List<FileInfo> getFileInfo(List<File> files){
		if (files == null) {
			return null;
		}
        final List<FileInfo> infos = new LinkedList<>();
        files.parallelStream().forEach(new Consumer<File>() {
            @Override
            public void accept(File file) {
                infos.add(new FileInfo()
                        .setPath(file.getPath())
                        .setName(FilenameUtils.getBaseName(file.getName()))
                        .setLastModify(file.lastModified()));
            }
        });
        return infos;
    }

	/**
	 * 循环访问一个目录下的所有文件，并根据过滤器进行过滤,多个过滤器时需要同时满足
	 * @param path
	 * @param predicator  过滤器
	 * @return
	 * @throws IOException
	 */
    public static List<File> getFileList(Path path, final Predicate<Path> ... predicators) throws IOException {
        final List<File> files = new LinkedList<>();
        Files.walkFileTree(path, new SimpleFileVisitor<Path>(){
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) throws IOException {
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                long count = Stream.of(predicators).filter(new Predicate<Predicate<Path>>() {
                    @Override
                    public boolean test(Predicate<Path> predicate) {
                        return !predicate.test(file);//不通过的数量
                    }
                }).count();
                if (count == 0){
                    files.add(file.toFile());
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return files;
    }

}
