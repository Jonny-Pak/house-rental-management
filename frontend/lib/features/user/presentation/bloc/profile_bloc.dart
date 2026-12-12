import 'package:flutter_bloc/flutter_bloc.dart';
import 'package:dio/dio.dart';

import '../../data/repositories/user_repository.dart';
import 'profile_event.dart';
import 'profile_state.dart';

class ProfileBloc extends Bloc<ProfileEvent, ProfileState> {
  final UserRepository _userRepository;

  ProfileBloc(this._userRepository) : super(ProfileInitial()) {
    on<FetchProfileEvent>(_onFetchProfile);
    on<ChangeAvatarEvent>(_onChangeAvatar);
    on<ChangePhoneNumberEvent>(_onChangePhoneNumber);
    on<ProfileInterestsSaved>((event, emit) {
      final current = state;
      if (current is ProfileLoaded) {
        emit(ProfileLoaded(current.profile.withInterests(event.interests)));
      }
    });
  }

  Future<void> _onFetchProfile(
    FetchProfileEvent event,
    Emitter<ProfileState> emit,
  ) async {
    if (state is ProfilePhoneSaving || state is ProfileAvatarUploading) return;
    emit(ProfileLoading());
    try {
      final profile = await _userRepository.getProfile();
      emit(ProfileLoaded(profile));
    } on DioException catch (e) {
      final errorMsg =
          e.response?.data['message'] ?? e.message ?? 'Unknown error occurred';
      emit(ProfileError(errorMsg));
    } catch (e) {
      emit(ProfileError(e.toString()));
    }
  }

  Future<void> _onChangePhoneNumber(
    ChangePhoneNumberEvent event,
    Emitter<ProfileState> emit,
  ) async {
    final current = state;
    if (current is! ProfileLoaded ||
        current is ProfilePhoneSaving ||
        current is ProfileAvatarUploading) {
      return;
    }
    emit(ProfilePhoneSaving(current.profile));
    try {
      final updated = await _userRepository.updatePhoneNumber(
        event.phoneNumber,
      );
      emit(ProfilePhoneSaved(updated));
    } on DioException catch (error) {
      final data = error.response?.data;
      final message = data is Map ? data['message'] : null;
      emit(
        ProfilePhoneSaveError(
          current.profile,
          message is String
              ? message
              : 'Không thể lưu số điện thoại. Vui lòng thử lại.',
        ),
      );
    } catch (_) {
      emit(
        ProfilePhoneSaveError(
          current.profile,
          'Không thể lưu số điện thoại. Vui lòng thử lại.',
        ),
      );
    }
  }

  Future<void> _onChangeAvatar(
    ChangeAvatarEvent event,
    Emitter<ProfileState> emit,
  ) async {
    if (state is! ProfileLoaded ||
        state is ProfilePhoneSaving ||
        state is ProfileAvatarUploading) {
      return;
    }

    final currentState = state as ProfileLoaded;

    try {
      emit(ProfileAvatarUploading(currentState.profile));

      final uploadedUrl = await _userRepository.uploadImage(event.file);
      final updatedProfile = await _userRepository.updateAvatar(uploadedUrl);

      emit(ProfileLoaded(updatedProfile));
    } on DioException catch (e) {
      final errorMsg =
          e.response?.data['message'] ?? e.message ?? 'Unknown error occurred';
      emit(ProfileAvatarUploadError(currentState.profile, errorMsg));
      emit(currentState);
    } catch (e) {
      emit(ProfileAvatarUploadError(currentState.profile, e.toString()));
      emit(currentState);
    }
  }
}
