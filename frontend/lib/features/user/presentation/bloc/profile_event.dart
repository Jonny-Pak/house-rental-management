import 'package:flutter/foundation.dart';
import 'package:image_picker/image_picker.dart';

@immutable
abstract class ProfileEvent {}

class FetchProfileEvent extends ProfileEvent {}

class ChangePhoneNumberEvent extends ProfileEvent {
  final String phoneNumber;

  ChangePhoneNumberEvent(this.phoneNumber);
}

class ProfileInterestsSaved extends ProfileEvent {
  final List<String> interests;

  ProfileInterestsSaved(this.interests);
}

class ChangeAvatarEvent extends ProfileEvent {
  final XFile file;

  ChangeAvatarEvent(this.file);
}
